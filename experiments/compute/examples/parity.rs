use mytv_compute_prototype::{half_box_rgba,field::{tile_field,height_mesh,mesh_lengths}};
fn line<T:std::fmt::Display>(label:&str,values:impl IntoIterator<Item=T>){
    print!("{label}");
    for x in values {print!(" {x}");}
    println!();
}
fn next(s:&mut u32)->u32{*s=s.wrapping_mul(1664525).wrapping_add(1013904223);*s}
fn main(){
    let mut s=0x5eed1234u32;
    for case in 0..32{
        let w=1+(next(&mut s)%31) as usize;
        let h=1+(next(&mut s)%29) as usize;
        let mut pixels=vec![0u8;w*h*4];
        for p in pixels.chunks_exact_mut(4){
            let a=(next(&mut s)>>24) as u8;
            for x in &mut p[..3]{*x=((next(&mut s)>>24)*(a as u32)/255) as u8;}
            p[3]=a;
        }
        let mut out=vec![0;w.div_ceil(2)*h.div_ceil(2)*4];
        half_box_rgba(&pixels,w,h,&mut out).unwrap();
        line(&format!("rgba {case} {w} {h}"),out);
    }
    for case in 0..24{
        let seed=next(&mut s);
        let w=2+(next(&mut s)%17) as usize;
        let h=2+(next(&mut s)%19) as usize;
        let cells=1+next(&mut s)%16;
        let mut f=vec![0;w*h];tile_field(seed,w,h,cells,&mut f).unwrap();
        let (nv,ni)=mesh_lengths(w,h).unwrap();
        let mut v=vec![0;nv];let mut i=vec![0;ni];
        height_mesh(w,h,&f,&mut v,&mut i).unwrap();
        line(&format!("field {case} {w} {h} {cells}"),f);
        line("vertices",v);line("indices",i);
    }
}
