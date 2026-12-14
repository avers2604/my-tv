use mytv_compute_prototype::season::{grade_row, Scene};

fn main() {
    let scenes=[Scene::Lake,Scene::City,Scene::Coast,Scene::Window];
    let sizes=[(1,1),(67,43),(160,90),(320,180),(960,540)];
    for (s,&scene) in scenes.iter().enumerate() {
        for season in 0u8..=4 {
            for &(w,h) in &sizes {
                let mut seed=0x9e3779b9u32 ^ ((s as u32)*17+u32::from(season)*73+(w as u32)*5+h as u32);
                let mut hash=0xcbf29ce484222325u64;
                let mut row=vec![0u32;w];let mut mask=vec![0u32;w];
                for y in 0..h {
                    for x in 0..w {
                        seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);row[x]=seed;
                        seed=seed.wrapping_mul(1664525).wrapping_add(1013904223);mask[x]=seed;
                        if (x+y)%11==0 { mask[x]&=0x00ffffff; }
                    }
                    grade_row(scene,season,w,h,y,&mut row,&mask).unwrap();
                    for &p in &row { hash=(hash^u64::from(p)).wrapping_mul(0x100000001b3); }
                }
                println!("{},{},{}x{},{:016x}",s,season,w,h,hash);
            }
        }
    }
}
