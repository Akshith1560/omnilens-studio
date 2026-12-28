"""Produce a deterministic, uncompressed RGGB DNG with an identity XYZ matrix."""
from pathlib import Path
from struct import pack

tags = {}
for tag, value in [(256, 64), (257, 64), (258, 16), (259, 1), (262, 32803),
                   (273, 1024), (277, 1), (278, 64), (279, 8192), (50717, 4095)]:
    tags[tag] = (3, 1, pack('<H', value))
tags[271] = tags[272] = (2, 4, b'Lab\0')
tags[33421] = (3, 2, pack('<HH', 2, 2))
tags[33422] = (1, 4, bytes([0, 1, 1, 2]))
tags[50706] = (1, 4, bytes([1, 4, 0, 0]))
tags[50721] = (10, 9, pack('<I', 512))
tags[50728] = (5, 3, pack('<I', 600))
data = bytearray(pack('<2sHIH', b'II', 42, 8, len(tags)))
for tag, (kind, count, field) in sorted(tags.items()):
    data.extend(pack('<HHI4s', tag, kind, count, field))
data = data.ljust(1024, b'\0')
for i in range(9):
    data[512+i*8:520+i*8] = pack('<ii', int(i % 4 == 0), 1)
data[600:624] = pack('<II', 1, 1) * 3
data.extend(pack('<H', 1365) * 4096)
Path(__file__).with_name('neutral.dng').write_bytes(data)
