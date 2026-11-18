'use client';
import {useEffect,useRef} from 'react';

export function OmegaLogo3D(){
 const canvasRef=useRef<HTMLCanvasElement>(null);
 useEffect(()=>{
  if(!canvasRef.current||typeof window==='undefined')return;
  const reduce=matchMedia('(prefers-reduced-motion:reduce)').matches;
  const cv=canvasRef.current;

  // Load Three.js dynamically
  const script=document.createElement('script');
  script.src='https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js';
  let dispose:(()=>void)|undefined;
  let active=true;
  script.onload=()=>{
   if(!active)return;
   // @ts-ignore
   const THREE=window.THREE;
   if(!THREE)return;

   const R=new THREE.WebGLRenderer({canvas:cv,antialias:true,alpha:true});
   R.setPixelRatio(Math.min(devicePixelRatio,2));
   const S=new THREE.Scene();S.fog=new THREE.FogExp2(0x143426,0.045);
   const Cam=new THREE.PerspectiveCamera(45,1,0.1,100);Cam.position.set(0,0.4,9);

   // Omega silhouette
   const k=0.032,P=function(x:number,y:number){return [(x-200)*k,(108-y)*k]};
   const sh=new THREE.Shape(),f=P(85,190);sh.moveTo(f[0],f[1]);
   function L(x:number,y:number){const p=P(x,y);sh.lineTo(p[0],p[1])}
   function C(a:number,b:number,c:number,d:number,e:number,g:number){const p=P(a,b),q=P(c,d),r=P(e,g);sh.bezierCurveTo(p[0],p[1],q[0],q[1],r[0],r[1])}
   L(85,172);L(138,172);C(100,145,82,115,82,85);C(82,40,130,12,200,12);C(270,12,318,40,318,85);C(318,115,300,145,262,172);
   L(315,172);L(315,190);L(220,190);L(220,168);C(262,140,280,115,280,88);C(280,58,250,38,200,38);C(150,38,120,58,120,88);
   C(120,115,138,140,180,168);L(180,190);

   const geo=new THREE.ExtrudeGeometry(sh,{depth:0.9,bevelEnabled:true,bevelThickness:0.12,bevelSize:0.1,bevelSegments:4,curveSegments:40});
   geo.center();
   const mat=new THREE.MeshStandardMaterial({color:0xf47b20,metalness:0.85,roughness:0.28,emissive:0xb83808,emissiveIntensity:0.6});
   const logo=new THREE.Group();const mesh=new THREE.Mesh(geo,mat);logo.add(mesh);
   const edges=new THREE.LineSegments(new THREE.EdgesGeometry(geo,25),new THREE.LineBasicMaterial({color:0xffb45e,transparent:true,opacity:0.9}));
   logo.add(edges);
   const wire=new THREE.Mesh(geo,new THREE.MeshBasicMaterial({color:0xff8b36,wireframe:true,transparent:true,opacity:0.18}));
   wire.scale.setScalar(1.015);logo.add(wire);
   logo.position.y=0.9;S.add(logo);

   // lights
   S.add(new THREE.AmbientLight(0xffc28b,0.8));
   const l1=new THREE.PointLight(0xffa231,60,30),l2=new THREE.PointLight(0xff5722,60,30);S.add(l1,l2);

   // orbit rings
   const rings:any[]=[];
   [3.6,4.3,5.0].forEach(function(r,i){
    const m=new THREE.Mesh(new THREE.TorusGeometry(r,0.012,8,160),new THREE.MeshBasicMaterial({color:i===1?0xffa231:0xe8643c,transparent:true,opacity:0.55}));
    m.rotation.x=1.2+i*0.35;m.rotation.y=i*0.6;m.position.y=0.9;S.add(m);rings.push(m);
    const d=new THREE.Mesh(new THREE.SphereGeometry(0.06,12,12),new THREE.MeshBasicMaterial({color:0xfbf8f2}));m.add(d);m.userData.dot=d;m.userData.r=r;
   });

   // floor grid
   const grid=new THREE.GridHelper(40,40,0x58836b,0x1f4d3a);grid.position.y=-2.6;grid.material.transparent=true;grid.material.opacity=0.5;S.add(grid);

   // particles
   const N=500,pp=new Float32Array(N*3);
   for(let i=0;i<N;i++){pp[i*3]=(Math.random()-.5)*26;pp[i*3+1]=(Math.random()-.5)*14;pp[i*3+2]=(Math.random()-.5)*20-3}
   const pg=new THREE.BufferGeometry();pg.setAttribute('position',new THREE.BufferAttribute(pp,3));
   const pts=new THREE.Points(pg,new THREE.PointsMaterial({color:0xffb45e,size:0.04,transparent:true,opacity:0.8}));S.add(pts);

   function size(){const w=cv.clientWidth,h=cv.clientHeight;R.setSize(w,h,false);Cam.aspect=w/h;Cam.position.z=w/h<0.8?13:9;Cam.updateProjectionMatrix()}
   const resizeObs=new ResizeObserver(size);resizeObs.observe(cv);size();

   let mx=0,my=0;
   const handleMove=(e:MouseEvent|TouchEvent)=>{
    const x='touches'in e?e.touches[0].clientX:e.clientX;
    const y='touches'in e?e.touches[0].clientY:e.clientY;
    mx=x/window.innerWidth-.5;my=y/window.innerHeight-.5;
   };
   window.addEventListener('pointermove',handleMove as any);

   const t0=performance.now();let animId:number;
   function ease(x:number){return 1-Math.pow(1-x,3)}
   function frame(now:number){
    const t=(now-t0)/1000,intro=reduce?1:Math.min(t/2.4,1),e=ease(intro);
    logo.scale.setScalar(0.3+0.7*e);
    mat.opacity=1;wire.material.opacity=0.18+0.5*(1-e);
    mesh.material.emissiveIntensity=0.5+0.25*Math.sin(t*2);
    const spin=reduce?0:t;
    mat.color.setHSL(0.065+0.025*Math.sin(spin*0.5),0.9,0.54);
    l1.color.setHSL(0.075+0.025*Math.sin(spin*0.4),1,0.6);
    logo.rotation.y=(1-e)*Math.PI*2+Math.sin(spin*0.6)*0.55+mx*0.6;
    logo.rotation.x=Math.sin(spin*0.45)*0.12+my*0.35;
    logo.position.y=0.9+(reduce?0:Math.sin(t*1.2)*0.1);
    l1.position.set(Math.cos(spin*0.8)*6,3,Math.sin(spin*0.8)*6);
    l2.position.set(Math.cos(spin*0.8+Math.PI)*6,-1,Math.sin(spin*0.8+Math.PI)*6);
    rings.forEach(function(r,i){
     r.rotation.z+=reduce?0:0.004*(i+1);
     const a=t*(0.8+i*0.3)+i*2;r.userData.dot.position.set(Math.cos(a)*r.userData.r,Math.sin(a)*r.userData.r,0);
     r.scale.setScalar(0.4+0.6*e);
    });
    pts.rotation.y=reduce?0:t*0.02;
    grid.position.z=reduce?0:(t*0.6)%1;
    R.render(S,Cam);
    if(!reduce||t<0.2)animId=requestAnimationFrame(frame);
   }
   animId=requestAnimationFrame(frame);

   dispose=()=>{
    cancelAnimationFrame(animId);
    resizeObs.disconnect();
    window.removeEventListener('pointermove',handleMove as any);
    S.traverse((object:any)=>{object.geometry?.dispose();if(object.material){const materials=Array.isArray(object.material)?object.material:[object.material];materials.forEach((material:any)=>material.dispose());}});
    R.dispose();
   };
  };
  document.head.appendChild(script);
  return()=>{active=false;dispose?.();if(script.parentNode)script.parentNode.removeChild(script);};
 },[]);

 return <canvas ref={canvasRef} style={{position:'absolute',inset:0,width:'100%',height:'100%',display:'block'}}/>;
}
