use mytv_compute_prototype::aquarium::{fish,bubbles,plant_mesh};
use std::io::{self,Write,BufWriter};
fn next(seed:&mut u32)->f32{*seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);(*seed>>8) as f32/16777216.0}
fn main()->io::Result<()>{
    let mut out=BufWriter::new(io::stdout().lock());
    for n in [5usize,12,18,48]{for fixture in 0u32..32{
        let mut seed=0x9e3779b9u32^((n as u32)*17+fixture);
        let phase=next(&mut seed)*1200.0-300.0;
        let mut x=vec![0.0;n];let mut y=vec![0.0;n];let mut s=vec![0.0;n];
        let mut f=vec![0.0;5*n];let mut b=vec![0.0;4*n];let mut plant=[0.0;90];
        for i in 0..n{x[i]=next(&mut seed);y[i]=next(&mut seed);s[i]=0.65+0.7*next(&mut seed);}
        fish(&x,&y,n,phase,&mut f).unwrap();bubbles(&x,&y,&s,n,phase,&mut b).unwrap();
        plant_mesh(4,8,phase,fixture as i32,x[0],0.65,&mut plant).unwrap();
        for v in f.into_iter().chain(b).chain(plant){out.write_all(&v.to_be_bytes())?;}
    }}
    out.flush()
}
