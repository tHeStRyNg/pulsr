import io
import struct
import unittest
import zlib

from history_audit import audit, crc16


def sample(index=1, stamp=10, bpm=70, layout=18):
    header = bytes.fromhex('aa 01 74 00 00 00')
    body = bytearray(112)
    body[:2] = bytes([47, layout])
    struct.pack_into('<II', body, 3, index, stamp)
    struct.pack_into('<BBH', body, 14, bpm, 1, 800)
    return header + struct.pack('<H', crc16(header)) + body + struct.pack('<I', zlib.crc32(body))


class AuditTest(unittest.TestCase):
    def test_counts(self):
        result = audit(io.BytesIO(sample()*2 + sample(2, 11) + sample(layout=19)
                                  + sample(stamp=9) + sample(bpm=0)), 10, 11)
        self.assertEqual(result, dict(frames=6, duplicates=1, candidate_hr_seconds=2,
                                     candidate_seconds_with_rr=2, unknown_history_layout=1,
                                     outside_window=1, invalid_candidate=1))

    def test_conflict(self):
        result = audit(io.BytesIO(sample()+sample(2)+sample(2, 11)), 10, 11)
        self.assertEqual(result['ambiguous'], 3)
        self.assertEqual(result['candidate_hr_seconds'], 0)

    def test_damage(self):
        self.assertEqual(crc16(b'123456789'), 0x4b37)
        for data in [sample()[:-1], sample()[:4], sample()[:-4]+bytes(4), bytes(8)]:
            with self.assertRaises(ValueError):
                audit(io.BytesIO(data), 10, 11)
