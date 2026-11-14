package com.example.omega.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StoreSettings {
    private final JdbcTemplate db;
    @Value("${app.whatsapp.number:}") private String whatsapp;
    public String whatsapp() {
        var rows=db.queryForList("SELECT setting_value,version FROM settings WHERE setting_key='site.whatsapp'");
        if(rows.isEmpty())return whatsapp;
        var row=rows.getFirst();String saved=Objects.toString(row.get("setting_value"),"");
        return ((Number)row.get("version")).longValue()==0&&saved.isBlank()?whatsapp:saved;
    }
    public Map<String,String> publicSettings() {
        var result=new LinkedHashMap<String,String>();
        db.queryForList("SELECT setting_key,setting_value FROM settings WHERE is_public=true AND setting_key LIKE 'site.%'").forEach(r->result.put(r.get("setting_key").toString().substring(5),Objects.toString(r.get("setting_value"),"")));
        result.put("whatsapp",whatsapp());return result;
    }
}
