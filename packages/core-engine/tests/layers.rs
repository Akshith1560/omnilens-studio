use core_engine::{gpu::*, portrait::*};
const ID: [f32; 8] = [1., 0., 0., 0., 0., 1., 0., 0.];
#[test]
fn masks() {
    use MaskOp::*;
    for a in [0., 1.] {
        for b in [0., 1.] {
            assert_eq!(combine(a, b, Add), a.max(b));
            assert_eq!(combine(a, b, Subtract), (a - b).max(0.));
            assert_eq!(combine(a, b, Intersect), a.min(b));
            assert_eq!(combine(a, b, Invert), 1. - a);
        }
    }
    let src = [0., 0., 1., 0., 0.];
    assert_eq!(retouch(&src, 5, &[1.; 5], 0., 1.).unwrap(), src);
    assert_eq!(retouch(&src, 5, &[1.; 5], 0., 0.).unwrap()[2], 0.375);
}
#[test]
fn all_modes() {
    let engine = Engine::new().unwrap();
    let layer = Layer {
        rgba: &[192, 192, 192, 255],
        mask: &[1.],
        opacity: 1.,
        mode: 0,
        inverse: ID,
    };
    let base = [64, 64, 64, 255];
    for (mode, expected) in [
        192, 48, 208, 96, 64, 192, 128, 160, 161, 96, 255, 1, 0, 85, 255, 1,
    ]
    .into_iter()
    .enumerate()
    {
        let result = engine
            .composite(
                1,
                1,
                &base,
                &[Layer {
                    mode: mode as u32,
                    ..layer
                }],
            )
            .unwrap();
        assert!(result[0].abs_diff(expected) <= 1, "mode {mode}: {result:?}");
    }
    assert_eq!(
        engine
            .composite(
                1,
                1,
                &base,
                &[
                    layer,
                    Layer {
                        mask: &[0.],
                        ..layer
                    }
                ]
            )
            .unwrap(),
        layer.rgba
    );
}

#[cfg(target_os = "linux")]
#[test]
#[ignore = "isolated 12 MP memory regression"]
fn repeated_frames() {
    let engine = Engine::new().unwrap();
    let pixels = vec![127u8; 4000 * 3000 * 4];
    let mask = vec![0.7; 4000 * 3000];
    let layer = Layer {
        rgba: &pixels,
        mask: &mask,
        opacity: 1.,
        mode: 2,
        inverse: ID,
    };
    let mut rss = vec![];
    let before = engine.live_resources().unwrap();
    println!("Initial resources {before:?}");
    for _ in 0..8 {
        let result = engine.composite(4000, 3000, &pixels, &[layer]).unwrap();
        assert_eq!(result.len(), 48000000);
        assert_eq!(result[0], result[47999996]);
        drop(result);
        assert_eq!(engine.live_resources().unwrap(), before);
        let status = std::fs::read_to_string("/proc/self/status").unwrap();
        rss.push(
            status
                .lines()
                .find(|s| s.starts_with("VmRSS:"))
                .unwrap()
                .split_whitespace()
                .nth(1)
                .unwrap()
                .parse::<i64>()
                .unwrap(),
        );
    }
    println!("RSS KiB {rss:?}");
    assert!(
        rss[7] - rss[3] < 16384,
        "retained memory after warmup exceeded 16 MiB"
    );
}

#[test]
fn translation_and_transparent_over() {
    let engine = Engine::new().unwrap();
    let mut inverse = ID;
    inverse[2] = -0.5;
    let layer = Layer {
        rgba: &[255, 0, 0, 128, 0, 255, 0, 255],
        mask: &[1., 1.],
        opacity: 0.5,
        mode: 0,
        inverse,
    };
    assert_eq!(
        engine.composite(2, 1, &[0; 8], &[layer]).unwrap(),
        vec![0, 0, 0, 0, 255, 0, 0, 64]
    );
}
#[test]
fn light_stability() {
    let e = Engine::new().unwrap();
    let run = |x| {
        e.light(
            [3, 1],
            &[100; 12],
            &[[0., 0., 1., 0.]; 3],
            [x, 0.5, 1., 1.],
            0.4,
        )
        .unwrap()
    };
    let left = run(0.);
    let right = run(1.);
    assert_eq!(left[0], right[8]);
    assert!(left[0] > left[8]);
    assert_eq!(left[3], 100);
    assert_eq!(
        e.light([1, 1], &[100; 4], &[[0.; 4]], [0.5, 0.5, 0., 0.], 0.)
            .unwrap(),
        [60, 60, 60, 100]
    );
}
