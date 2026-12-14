"""Aggregate one private WHOOP format-1 history stream. No device or network access."""
import argparse
from collections import Counter
import json
import struct
import sys
import zlib


def crc16(data):
    crc = 0xffff
    for byte in data:
        crc ^= byte
        for _ in range(8):
            crc = (crc >> 1) ^ (0xa001 if crc & 1 else 0)
    return crc


def audit(stream, start, end):
    """Require one device and clock epoch. Fail closed on damaged framing."""
    if not 0 <= start <= end <= 0xffffffff:
        raise ValueError("invalid UTC second window")
    counts = Counter()
    rows = {}
    times = Counter()
    indexes = Counter()
    while header := stream.read(8):
        if (len(header) != 8 or header[:2] != b'\xaa\x01'
                or crc16(header[:6]) != int.from_bytes(header[6:], 'little')):
            raise ValueError("invalid or incomplete header")
        size = int.from_bytes(header[2:4], 'little')
        if not 8 <= size <= 4088 or size % 4:
            raise ValueError("unsupported frame size")
        payload = stream.read(size)
        if len(payload) != size or zlib.crc32(payload[:-4]) != int.from_bytes(payload[-4:], 'little'):
            raise ValueError("truncated or damaged payload")
        counts['frames'] += 1
        if payload[0] != 47:
            counts['other_frames'] += 1
            continue
        if payload[1] != 18 or size != 116:
            counts['unknown_history_layout'] += 1
            continue
        index, stamp = struct.unpack_from('<II', payload, 3)
        bpm, rr = payload[14:16]
        if not start <= stamp <= end:
            counts['outside_window'] += 1
        elif rr > 4 or not 20 <= bpm <= 250 or 0 in struct.unpack_from(f'<{rr}H', payload, 16):
            counts['invalid_candidate'] += 1
        elif payload in rows:
            counts['duplicates'] += 1
        else:
            rows[payload] = (index, stamp, rr)
            times[stamp] += 1
            indexes[index] += 1
    for index, stamp, rr in rows.values():
        if indexes[index] > 1 or times[stamp] > 1:
            counts['ambiguous'] += 1
        else:
            counts['candidate_hr_seconds'] += 1
            counts['candidate_seconds_with_rr'] += int(rr > 0)
    return dict(frames=0, candidate_hr_seconds=0, candidate_seconds_with_rr=0) | dict(counts)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('first_utc_second', type=int)
    parser.add_argument('last_utc_second', type=int)
    args = parser.parse_args()
    try:
        print(json.dumps(audit(sys.stdin.buffer, args.first_utc_second, args.last_utc_second)))
    except ValueError as error:
        parser.error(str(error))
