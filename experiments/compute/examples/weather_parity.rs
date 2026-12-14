use mytv_compute_prototype::weather::{Particle,advance};
use std::io::{self,Write,BufWriter};
fn next(seed:&mut u32)->f32{
    *seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);
    (*seed>>8) as f32/16777216.0
}
fn main()->io::Result<()>{
    let mut out=BufWriter::new(io::stdout().lock());
    for n in [1usize,48,160,256]{for fixture in 0u32..32{
        let mut seed=0x9e3779b9u32^((n as u32)*17+fixture);
        let dt=next(&mut seed)*0.3;let phase=next(&mut seed)*600.0;let wind=next(&mut seed)*2.0-1.0;
        let mut origins=vec![0.0;n];let mut speed=vec![0.0;n];let mut positions=Vec::with_capacity(n);
        for i in 0..n{
            origins[i]=next(&mut seed);speed[i]=0.5+next(&mut seed);
            positions.push(Particle{rx:next(&mut seed),ry:next(&mut seed),sx:next(&mut seed),sy:next(&mut seed)});
        }
        advance(&origins,&speed,&mut positions,dt,phase,wind,fixture&1!=0,fixture&2!=0).unwrap();
        for p in positions{for v in [p.rx,p.ry,p.sx,p.sy]{out.write_all(&v.to_be_bytes())?;}}
    }}
    out.flush()
}
