//! Run cargo run -p core-engine --example neutral_dng -- output.dng
fn neutral() -> Vec<u8> {
    // TIFF tag, field type, element count, inline value or offset.
    let tags: [(u16, u16, u32, u32); 17] = [
        (256, 3, 1, 64),
        (257, 3, 1, 64),
        (258, 3, 1, 16),
        (259, 3, 1, 1),
        (262, 3, 1, 32803),
        (271, 2, 4, u32::from_le_bytes(*b"Lab\0")),
        (272, 2, 4, u32::from_le_bytes(*b"Lab\0")),
        (273, 3, 1, 1024),
        (277, 3, 1, 1),
        (278, 3, 1, 64),
        (279, 3, 1, 8192),
        (33421, 3, 2, 0x20002),
        (33422, 1, 4, u32::from_le_bytes([0, 1, 1, 2])),
        (50706, 1, 4, u32::from_le_bytes([1, 4, 0, 0])),
        (50717, 3, 1, 4095),
        (50721, 10, 9, 512),
        (50728, 5, 3, 600),
    ];
    let mut data = b"II*\0\x08\0\0\0".to_vec();
    data.extend((tags.len() as u16).to_le_bytes());
    for (tag, kind, count, value) in tags {
        data.extend(tag.to_le_bytes());
        data.extend(kind.to_le_bytes());
        data.extend(count.to_le_bytes());
        data.extend(value.to_le_bytes());
    }
    data.resize(512, 0);
    for i in 0..9 {
        data.extend(u32::from(i % 4 == 0).to_le_bytes());
        data.extend(1u32.to_le_bytes());
    }
    data.resize(600, 0);
    data.extend(1u32.to_le_bytes().repeat(6));
    data.resize(1024, 0);
    data.extend(1365u16.to_le_bytes().repeat(4096));
    data
}
fn main() -> std::io::Result<()> {
    let output = std::env::args_os().nth(1).expect("supply output.dng");
    std::fs::write(output, neutral())
}
#[test]
fn matches_fixture() {
    assert_eq!(neutral().as_slice(), include_bytes!("../tests/neutral.dng"));
}
