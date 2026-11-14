package com.example.omega.admin;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.io.*;
import javax.imageio.ImageIO;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    private long actor(HttpServletRequest http, boolean admin) {
        if(http.getUserPrincipal()==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Войдите в аккаунт");
        var rows=db.queryForList("SELECT u.id,r.role FROM users u JOIN user_roles r ON r.user_id=u.id WHERE u.email=? AND u.enabled=true AND u.account_locked=false",http.getUserPrincipal().getName());
        return rows.stream().filter(r->"ADMIN".equals(r.get("role")) || !admin && "MANAGER".equals(r.get("role")))
          .map(r->((Number)r.get("id")).longValue()).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"Нет доступа к этому разделу"));
    }
    private List<String> columns(AdminSchema.Resource r) {
        var c=new LinkedHashSet<String>();c.add("id");
        if(!r.key().equals("audit_log")) c.add("version");
        r.fields().stream().map(AdminSchema.Field::key).filter(k->!k.equals("roles")).forEach(c::add);c.addAll(r.readOnly());return List.copyOf(c);
    }
    private Map<String,Object> row(AdminSchema.Resource r,long id) {
        var rows=db.queryForList("SELECT "+String.join(",",columns(r))+" FROM "+r.key()+" WHERE id=?",id);
        if(rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Запись не найдена");
        var result=rows.getFirst();
        for(var field:r.fields()) if(field.type().equals("ref")&&result.get(field.key())!=null) {
            var related=db.queryForList("SELECT name FROM "+field.options().getFirst()+" WHERE id=?",result.get(field.key()));
            if(!related.isEmpty())result.put(field.key()+"_name",related.getFirst().get("name"));
        }
        for(String key:r.readOnly()) if(result.get(key)!=null&&(key.equals("product_id")||key.equals("user_id"))) {
            String table=key.equals("product_id")?"products":"users";
            String nameColumn=key.equals("product_id")?"name":"COALESCE(full_name,email)";
            var related=db.queryForList("SELECT "+nameColumn+" AS name FROM "+table+" WHERE id=?",result.get(key));
            if(!related.isEmpty())result.put(key+"_name",related.getFirst().get("name"));
        }
        if(r.key().equals("audit_log")&&result.get("entity_type")!=null&&result.get("entity_id")!=null) {
            String entity=Objects.toString(result.get("entity_type"));
            if(AdminSchema.ALL.stream().anyMatch(item->item.key().equals(entity))) {
                String column=List.of("name","title","request_number","setting_key","email","code").stream().filter(c->columns(AdminSchema.get(entity)).contains(c)).findFirst().orElse("id");
                var related=db.queryForList("SELECT "+column+" AS name FROM "+entity+" WHERE id=?",result.get("entity_id"));
                if(!related.isEmpty())result.put("entity_id_name",related.getFirst().get("name"));
            }
        }
        if(r.key().equals("users"))result.put("roles",db.queryForList("SELECT role FROM user_roles WHERE user_id=? ORDER BY role",String.class,id));
        if(r.key().equals("audit_log")) for(String k:List.of("old_values","new_values")) if(result.get(k)!=null)result.put(k,result.get(k).toString());
        return result;
    }
    @GetMapping("/schema") public List<AdminSchema.Resource> schema(HttpServletRequest h) {
        actor(h,false);boolean admin;
        try {actor(h,true);admin=true;}catch(ResponseStatusException ex){admin=false;}
        boolean all=admin;return AdminSchema.ALL.stream().filter(r->all||r.manager()).toList();
    }
    @GetMapping("/lookup/{resource}") public List<Map<String,Object>> lookup(@PathVariable String resource,@RequestParam(defaultValue="")String q,HttpServletRequest h) {
        actor(h,false);
        if(!List.of("products","brands","categories","attributes").contains(resource))throw new IllegalArgumentException("Неизвестный справочник");
        return db.queryForList("SELECT id,name FROM "+resource+" WHERE lower(name) LIKE ? OR CAST(id AS text)=? ORDER BY name,id LIMIT 100", "%"+q.toLowerCase(Locale.ROOT)+"%",q);
    }
    @GetMapping("/{resource}") public Map<String,Object> list(@PathVariable String resource,@RequestParam(defaultValue="")String q,
        @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="")String status,@RequestParam(defaultValue="")String from,@RequestParam(defaultValue="")String to,HttpServletRequest h) {
        var r=AdminSchema.get(resource);actor(h,!r.manager());page=Math.max(0,Math.min(page,100000));
        List<Object> args=new ArrayList<>();String where=" WHERE 1=1";
        var search=columns(r).stream().filter(k->List.of("name","sku","model_name","email","request_number","title","code","setting_key","entity_type","comment").contains(k)).toList();
        if(!q.isBlank()&&!search.isEmpty()) {where+=" AND ("+String.join(" OR ",search.stream().map(k->"lower("+k+") LIKE ?").toList())+")";search.forEach(k->args.add("%"+q.trim().toLowerCase(Locale.ROOT)+"%"));}
        if(!status.isBlank()&&columns(r).contains("status")){where+=" AND status=?";args.add(status);}
        if(!from.isBlank()){where+=" AND created_at>=?";args.add(OffsetDateTime.parse(from));}
        if(!to.isBlank()){where+=" AND created_at<?";args.add(OffsetDateTime.parse(to));}
        long count=db.queryForObject("SELECT count(*) FROM "+resource+where,Long.class,args.toArray());
        args.add(30);args.add(page*30);
        var ids=db.queryForList("SELECT id FROM "+resource+where+" ORDER BY id DESC LIMIT ? OFFSET ?",Long.class,args.toArray());
        return Map.of("content",ids.stream().map(id->row(r,id)).toList(),"totalElements",count,"totalPages",(count+29)/30,"number",page);
    }
    @GetMapping("/{resource}/{id}") public Map<String,Object> detail(@PathVariable String resource,@PathVariable long id,HttpServletRequest h) {
        var r=AdminSchema.get(resource);actor(h,!r.manager());var result=row(r,id);
        if(resource.equals("requests")) {
            result.put("items",db.queryForList("SELECT product_name,product_sku,quantity,price_at_time,subtotal FROM request_items WHERE request_id=? ORDER BY id",id));
            result.put("history",db.queryForList("SELECT action,new_values::text,created_at FROM audit_log WHERE entity_type='requests' AND entity_id=? ORDER BY id DESC",id));
        }
        if(resource.equals("products")) {
            result.put("images",db.queryForList("SELECT id,version,image_url,alt_text,display_order,is_primary FROM product_images WHERE product_id=? ORDER BY display_order,id",id));
            result.put("attributes",db.queryForList("SELECT pa.id,pa.version,pa.attribute_id,a.name,pa.value FROM product_attributes pa JOIN attributes a ON a.id=pa.attribute_id WHERE pa.product_id=? ORDER BY a.name",id));
        }
        return result;
    }
    private LinkedHashMap<String,Object> validate(AdminSchema.Resource r,Map<String,Object> input) {
        var out=new LinkedHashMap<String,Object>();
        for(var f:r.fields()) {
            Object v=input.get(f.key());String s=v==null?"":v.toString().trim();
            if(f.required() && s.isEmpty())throw new IllegalArgumentException("Заполните поле: "+f.label());
            try {
                v=s.isEmpty()?null:s;
                if(f.type().equals("bool")) {if(!s.isEmpty()&&!List.of("true","false").contains(s))throw new IllegalArgumentException();v=Boolean.valueOf(s);}
                else if(f.type().equals("roles")) {if(!(input.get(f.key()) instanceof List<?> roles)||roles.isEmpty()||!f.options().containsAll(roles))throw new IllegalArgumentException();v=input.get(f.key());}
                else if(v!=null) switch(f.type()) {
                    case "number","ref" -> {long n=Long.parseLong(s);if(n<0||n>Integer.MAX_VALUE||f.type().equals("ref")&&n==0)throw new IllegalArgumentException();v=n;}
                    case "money" -> {var n=new BigDecimal(s);if(n.signum()<0||n.scale()>2||n.precision()>19)throw new IllegalArgumentException();v=n;}
                    case "date" -> v=OffsetDateTime.parse(s);
                    case "select" -> {if(!f.options().contains(s))throw new IllegalArgumentException();}
                    case "slug" -> {if(!s.matches("[a-zA-Z0-9_-]+"))throw new IllegalArgumentException();}
                    case "image","url" -> {if(!safeUrl(s))throw new IllegalArgumentException();}
                    default -> {}
                }
                if(v instanceof String text && text.length()>(f.type().equals("textarea")?20000:f.type().equals("image")||f.type().equals("url")?500:255))throw new IllegalArgumentException();
            }catch(Exception ex){throw new IllegalArgumentException("Некорректное значение: "+f.label());}
            out.put(f.key(),v);
        }
        for(var f:r.fields()) if(f.type().equals("ref")&&out.get(f.key())!=null) {
            if(db.queryForObject("SELECT count(*) FROM "+f.options().getFirst()+" WHERE id=?",Long.class,out.get(f.key()))==0)throw new IllegalArgumentException("Не найдена запись: "+f.label());
        }
        if(out.get("valid_from")!=null&&out.get("valid_until")!=null&&((OffsetDateTime)out.get("valid_from")).isAfter((OffsetDateTime)out.get("valid_until")))throw new IllegalArgumentException("Конец периода должен быть позже начала");
        if("PERCENTAGE".equals(out.get("discount_type"))&&((BigDecimal)out.get("discount_value")).compareTo(BigDecimal.valueOf(100))>0)throw new IllegalArgumentException("Скидка не может превышать 100%");
        if(r.key().equals("reviews")&&"REJECTED".equals(out.get("status"))&&out.get("moderation_comment")==null)throw new IllegalArgumentException("Укажите причину отклонения");
        return out;
    }
    public static boolean safeUrl(String s) {return s.matches("/(?!/)[^\\s\\\\]*")||s.matches("https?://[^\\s\\\\]+");}
    private void audit(long user,String type,long id,Object before,Object after) {
        db.update("INSERT INTO audit_log(user_id,entity_type,entity_id,action,old_values,new_values) VALUES (?,?,?,?,CAST(? AS jsonb),CAST(? AS jsonb))",user,type,id,before==null?"CREATE":"UPDATE",json.writeValueAsString(before),json.writeValueAsString(after));
    }
    private Map<String,Object> save(String resource,Long id,Map<String,Object> body,long user,boolean dry) {
        var r=AdminSchema.get(resource);
        if(resource.equals("audit_log")||id==null&&!r.create())throw new IllegalArgumentException("Создание или изменение запрещено");
        if(id!=null) db.queryForList("SELECT id FROM "+resource+" WHERE id=? FOR UPDATE",id);
        var before=id==null?null:row(r,id);var values=validate(r,body);
        if(before!=null&&!Objects.equals(String.valueOf(before.get("version")),String.valueOf(body.get("version"))))throw new ResponseStatusException(HttpStatus.CONFLICT,"Запись уже изменена. Закройте форму и откройте заново.");
        if(resource.equals("categories")&&values.get("parent_id")!=null) {
            var parents=db.queryForList("WITH RECURSIVE ancestors AS (SELECT id,parent_id FROM categories WHERE id=? UNION SELECT c.id,c.parent_id FROM categories c JOIN ancestors a ON c.id=a.parent_id) SELECT id FROM ancestors",Long.class,values.get("parent_id"));
            if(id!=null&&parents.contains(id))throw new IllegalArgumentException("Категория не может быть вложена сама в себя");
        }
        if(resource.equals("settings")) {
            String key=before.get("setting_key").toString(),value=Objects.toString(values.get("setting_value"),"");
            if(key.equals("site.whatsapp")&&!value.isEmpty()&&!value.matches("[1-9][0-9]{7,14}"))throw new IllegalArgumentException("WhatsApp: международный номер без + и пробелов");
            if(List.of("site.logo","site.url","site.instagram","site.facebook","site.map_url").contains(key)&&!value.isEmpty()&&!safeUrl(value))throw new IllegalArgumentException("Укажите корректную ссылку");
        }
        if(resource.equals("product_attributes")) {
            var attr=db.queryForMap("SELECT value_type,allowed_values FROM attributes WHERE id=?",values.get("attribute_id"));
            String value=values.get("value").toString();
            if("NUMBER".equals(attr.get("value_type")))try{new BigDecimal(value);}catch(NumberFormatException ex){throw new IllegalArgumentException("Характеристика должна быть числом");}
            if("BOOLEAN".equals(attr.get("value_type"))&&!List.of("true","false").contains(value))throw new IllegalArgumentException("Для логической характеристики укажите true или false");
            String allowed=Objects.toString(attr.get("allowed_values"),"");
            if(!allowed.isBlank()&&!allowed.lines().map(String::trim).toList().contains(value))throw new IllegalArgumentException("Значение не входит в список допустимых");
        }
        if(resource.equals("users")) {
            db.queryForList("SELECT id FROM users WHERE id IN (SELECT user_id FROM user_roles WHERE role='ADMIN') ORDER BY id FOR UPDATE");
            var roles=(List<?>)values.remove("roles");
            boolean removesAdmin=!roles.contains("ADMIN")||!Boolean.TRUE.equals(values.get("enabled"));
            if(id==user&&removesAdmin)throw new IllegalArgumentException("Нельзя лишить себя доступа администратора");
            if(removesAdmin&&((List<?>)before.get("roles")).contains("ADMIN")&&db.queryForObject("SELECT count(*) FROM users u JOIN user_roles r ON r.user_id=u.id WHERE r.role='ADMIN' AND u.enabled=true AND u.id<>?",Long.class,id)==0)throw new IllegalArgumentException("Нельзя отключить последнего администратора");
            if(!dry){db.update("DELETE FROM user_roles WHERE user_id=?",id);for(var role:roles)db.update("INSERT INTO user_roles(user_id,role) VALUES (?,?)",id,role);db.update("DELETE FROM spring_session WHERE principal_name=?",before.get("email"));}
        }
        if(dry)return Map.of("valid",true);
        if(id==null) {
            id=db.queryForObject("INSERT INTO "+resource+" ("+String.join(",",values.keySet())+") VALUES ("+String.join(",",Collections.nCopies(values.size(),"?"))+") RETURNING id",Long.class,values.values().toArray());
        }else {
            var params=new ArrayList<>(values.values());params.add(id);
            db.update("UPDATE "+resource+" SET "+String.join(",",values.keySet().stream().map(k->k+"=?").toList())+",version=version+1,updated_at=now() WHERE id=?",params.toArray());
        }
        if(resource.equals("reviews"))db.update("UPDATE reviews SET moderated_by=?,moderated_at=now() WHERE id=?",user,id);
        if(resource.equals("requests")&&"CONFIRMED".equals(values.get("status")))db.update("UPDATE requests SET confirmed_at=COALESCE(confirmed_at,now()) WHERE id=?",id);
        var after=row(r,id);audit(user,resource,id,before,after);return after;
    }
    @PostMapping("/{resource}") public Map<String,Object> create(@PathVariable String resource,@RequestBody Map<String,Object> body,HttpServletRequest h) {
        long user=actor(h,!AdminSchema.get(resource).manager());return tx.execute(t->save(resource,null,body,user,false));
    }
    @PutMapping("/{resource}/{id}") public Map<String,Object> update(@PathVariable String resource,@PathVariable long id,@RequestBody Map<String,Object> body,HttpServletRequest h) {
        long user=actor(h,!AdminSchema.get(resource).manager());return tx.execute(t->save(resource,id,body,user,false));
    }
    @PostMapping("/products/bulk") public Map<String,Object> bulk(@RequestBody Map<String,Object> body,HttpServletRequest h) {
        long user=actor(h,false);if(!(body.get("ids") instanceof List<?> ids)||ids.isEmpty()||ids.size()>100)throw new IllegalArgumentException("Выберите от 1 до 100 товаров");
        String key=Objects.toString(body.get("field"));if(!List.of("published","stock_status").contains(key))throw new IllegalArgumentException("Недопустимое поле");
        return tx.execute(t->{for(var id:ids){long n=Long.parseLong(id.toString());var data=row(AdminSchema.get("products"),n);data.put(key,body.get("value"));save("products",n,data,user,false);}return Map.of("updated",ids.size());});
    }
    @DeleteMapping("/{resource}/{id}") public Map<String,Object> remove(@PathVariable String resource,@PathVariable long id,@RequestParam long version,HttpServletRequest h) {
        var r=AdminSchema.get(resource);long user=actor(h,!r.manager());
        if(!r.create())throw new IllegalArgumentException("Удаление этого раздела запрещено");
        try{return tx.execute(t->{db.queryForList("SELECT id FROM "+resource+" WHERE id=? FOR UPDATE",id);var before=row(r,id);
            if(((Number)before.get("version")).longValue()!=version)throw new ResponseStatusException(HttpStatus.CONFLICT,"Запись уже изменена");
            db.update("DELETE FROM "+resource+" WHERE id=?",id);audit(user,resource,id,before,Map.of("deleted",true));return Map.of("deleted",true);});
        }catch(DataIntegrityViolationException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"Нельзя удалить: запись используется товарами, заказами или другими данными. Сначала удалите или измените связанные записи.");}
    }
    public record ImportBody(boolean preview,List<Map<String,Object>> rows) {}
    @PostMapping("/products/import") public List<Map<String,Object>> importProducts(@RequestBody ImportBody body,HttpServletRequest h) {
        long user=actor(h,false);if(body.rows()==null||body.rows().size()>500)throw new IllegalArgumentException("Не более 500 строк за импорт");
        var results=new ArrayList<Map<String,Object>>();int line=1;
        for(var input:body.rows()) {int n=++line;try {
            tx.execute(t->{var found=db.queryForList("SELECT id FROM products WHERE sku=?",Long.class,Objects.toString(input.get("sku"),""));Long id=found.isEmpty()?null:found.getFirst();
                var merged=id==null?new LinkedHashMap<String,Object>():row(AdminSchema.get("products"),id);
                merged.putIfAbsent("stock_status","CHECK_AVAILABILITY");merged.putAll(input);save("products",id,merged,user,false);if(body.preview())t.setRollbackOnly();return null;});
            results.add(Map.of("line",n,"ok",true,"message",body.preview()?"Проверено":"Сохранено"));
        }catch(Exception e){results.add(Map.of("line",n,"ok",false,"message",e instanceof DataIntegrityViolationException?"Дубликат SKU/URL или неверная ссылка на справочник":Objects.toString(e.getMessage(),"Ошибка строки")));}}
        return results;
    }
    @PostMapping("/upload") public Map<String,String> upload(@RequestParam MultipartFile file,HttpServletRequest h) throws IOException {
        actor(h,false);if(file.isEmpty()||file.getSize()>5*1024*1024)throw new IllegalArgumentException("Выберите PNG или JPEG до 5 МБ");
        try(var stream=ImageIO.createImageInputStream(file.getInputStream())) {
            var readers=ImageIO.getImageReaders(stream);if(!readers.hasNext())throw new IllegalArgumentException("Файл не является изображением");
            var reader=readers.next();try {reader.setInput(stream);String format=reader.getFormatName();
                if(!List.of("png","jpeg","jpg").contains(format.toLowerCase(Locale.ROOT))||(long)reader.getWidth(0)*reader.getHeight(0)>16000000)throw new IllegalArgumentException("Допустимы PNG/JPEG до 16 мегапикселей");
                var image=reader.read(0);var out=new ByteArrayOutputStream();ImageIO.write(image,"png",out);UUID id=UUID.randomUUID();
                db.update("INSERT INTO media_files(id,data) VALUES (?,?)",id,out.toByteArray());return Map.of("url","/api/v1/store/media/"+id);
            }finally{reader.dispose();}
        }
    }
    @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<Map<String,String>> conflict() {return ResponseEntity.status(409).body(Map.of("message","Такой артикул, URL или код уже существует, либо связанная запись недоступна."));}
}
