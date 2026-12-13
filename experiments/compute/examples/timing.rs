use mytv_compute_prototype::{half_box_rgba,field::{tile_field,height_mesh,mesh_lengths}};
use std::{hint::black_box,time::Instant};

const WARMUP:usize=12;
const SAMPLES:usize=11;
fn hash(values:impl IntoIterator<Item=u32>)->u32 {
    values.into_iter().fold(0x811c9dc5,|h,v|(h^v).wrapping_mul(0x01000193))
}
fn run(name:&str,mut work:impl FnMut()->(u128,u32)){
    for _ in 0..WARMUP {black_box(work());}
    for i in 0..SAMPLES {
        let (ns,checksum)=work();
        println!("{name},{i},{ns},{checksum}");
    }
}
fn rgba(w:usize,h:usize){
    let mut input=vec![0u8;w*h*4];
    let mut s=0x5eed1234u32;
    for p in input.chunks_exact_mut(4){
        s=s.wrapping_mul(1664525).wrapping_add(1013904223);
        let a=s>>24;
        for v in &mut p[..3]{
            s=s.wrapping_mul(1664525).wrapping_add(1013904223);
            *v=((s>>24)*a/255) as u8;
        }
        p[3]=a as u8;
    }
    let mut out=vec![0;w.div_ceil(2)*h.div_ceil(2)*4];
    run(&format!("rgba_{w}x{h}"),||{
        let start=Instant::now();
        half_box_rgba(black_box(&input),w,h,black_box(&mut out)).unwrap();
        let ns=start.elapsed().as_nanos();
        let sum=hash(black_box(&out).iter().map(|&v|v as u32));
        (ns,sum)
    });
}
fn grid(w:usize,h:usize){
    let mut field=vec![0;w*h];
    let (nv,ni)=mesh_lengths(w,h).unwrap();
    let mut vertices=vec![0;nv];let mut indices=vec![0;ni];
    run(&format!("field_mesh_{w}x{h}"),||{
        let start=Instant::now();
        tile_field(black_box(42),w,h,8,black_box(&mut field)).unwrap();
        height_mesh(w,h,black_box(&field),black_box(&mut vertices),black_box(&mut indices)).unwrap();
        let ns=start.elapsed().as_nanos();
        let sum=hash(field.iter().map(|&x|x as u32).chain(vertices.iter().map(|&x|x as u32)).chain(indices.iter().copied()));
        (ns,sum)
    });
}
fn main(){
    println!("case,sample,ns,checksum");
    rgba(1280,720);rgba(1920,1080);rgba(3840,2160);
    grid(128,128);grid(256,256);
}
