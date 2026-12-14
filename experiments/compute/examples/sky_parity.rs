use mytv_compute_prototype::sky::fill_frame;
use std::io::{self,Write,BufWriter};
fn main()->io::Result<()>{
    let mut out=BufWriter::new(io::stdout().lock());
    for (w,h) in [(1usize,1usize),(67,43),(160,90),(320,180)]{
        let mut seed=0x9e3779b9u32^((w*5+h) as u32);
        let mut mask=vec![0u32;w*h];let mut pixels=vec![0u32;w*h];
        for (i,p) in mask.iter_mut().enumerate(){
            seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);*p=seed;
            if i%11==0{*p&=0x00ffffff;}
            if i%13==0{*p=0xffff0000;}
        }
        for f in 0..8{
            fill_frame(&mask,w,h,f,&mut pixels).unwrap();
            for p in &pixels{out.write_all(&p.to_be_bytes())?;}
        }
    }
    out.flush()
}
