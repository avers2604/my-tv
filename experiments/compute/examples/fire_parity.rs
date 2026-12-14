use mytv_compute_prototype::fire::{sparks,ember};
use std::io::{self,Write,BufWriter};
fn next(seed:&mut u32)->f32{
    *seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);
    (*seed>>8) as f32/16777216.0
}
fn main()->io::Result<()>{
    let mut out=BufWriter::new(io::stdout().lock());
    for n in [1usize,8,18,32]{for fixture in 0u32..64{
        let mut seed=0x9e3779b9u32^((n as u32)*17+fixture);
        let phase=next(&mut seed)*1200.0-300.0;
        let mut x=vec![0.0;n];let mut y=vec![0.0;n];let mut s=vec![0.0;n];let mut a=vec![0.0;4*n];
        for i in 0..n{x[i]=next(&mut seed);y[i]=next(&mut seed);s[i]=0.6+next(&mut seed);}
        sparks(&x,&y,&s,n,phase,&mut a).unwrap();
        for v in a{out.write_all(&v.to_be_bytes())?;}
        for (i,&seed) in x.iter().enumerate(){out.write_all(&ember(phase,i as i32,seed).to_be_bytes())?;}
    }}
    out.flush()
}
