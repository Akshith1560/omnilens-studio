use std::mem::size_of;
/// Reject unsafe grid dimensions before allocating RGB LUT storage.
pub fn lut_bytes(side: usize) -> Option<usize> {
    (2..=256)
        .contains(&side)
        .then(|| side.pow(3) * 3 * size_of::<f32>())
}
#[test]
fn grid_limits() {
    assert_eq!(lut_bytes(1), None);
    assert_eq!(lut_bytes(2), Some(96));
    assert_eq!(lut_bytes(256), Some(201326592));
    assert_eq!(lut_bytes(usize::MAX), None);
}
