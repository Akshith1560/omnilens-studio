//! Regenerate the neutral RGGB DNG with cargo run -p core-engine --example generate.
use std::{collections::BTreeMap, fs, path::Path};

fn fixture() -> Vec<u8> {
    let mut tags = BTreeMap::<u16, (u16, u32, [u8; 4])>::new();
    for (id, value) in [
        (256, 64u32),
        (257, 64),
        (258, 16),
        (259, 1),
        (262, 32803),
        (273, 1024),
        (277, 1),
        (278, 64),
        (279, 8192),
        (50717, 4095),
    ] {
        tags.insert(id, (3, 1, value.to_le_bytes()));
    }
    for id in [271, 272] {
        tags.insert(id, (2, 4, *b"Lab\0"));
    }
    tags.insert(33421, (3, 2, [2, 0, 2, 0]));
    tags.insert(33422, (1, 4, [0, 1, 1, 2]));
    tags.insert(50706, (1, 4, [1, 4, 0, 0]));
    tags.insert(50721, (10, 9, 512u32.to_le_bytes()));
    tags.insert(50728, (5, 3, 600u32.to_le_bytes()));

    let mut bytes = b"II*\0\x08\0\0\0".to_vec();
    bytes.extend((tags.len() as u16).to_le_bytes());
    for (id, (kind, count, field)) in tags {
        bytes.extend(id.to_le_bytes());
        bytes.extend(kind.to_le_bytes());
        bytes.extend(count.to_le_bytes());
        bytes.extend(field);
    }
    bytes.resize(512, 0);
    for i in 0..9 {
        bytes.extend(u32::from(i % 4 == 0).to_le_bytes());
        bytes.extend(1u32.to_le_bytes());
    }
    bytes.resize(600, 0);
    bytes.extend(1u32.to_le_bytes().repeat(6));
    bytes.resize(1024, 0);
    bytes.extend(1365u16.to_le_bytes().repeat(4096));
    bytes
}

fn main() -> std::io::Result<()> {
    fs::write(
        Path::new(env!("CARGO_MANIFEST_DIR")).join("tests/neutral.dng"),
        fixture(),
    )
}

#[test]
fn identical_to_reference() {
    assert_eq!(fixture(), include_bytes!("../tests/neutral.dng").as_slice());
}
