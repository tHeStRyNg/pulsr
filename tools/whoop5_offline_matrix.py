#!/usr/bin/env python3
"""OFFLINE ONLY: enumerate framed WHOOP 5 command-payload hypotheses.

Nothing in this script opens BLE, serial, USB, network, or a device. stdout is
the entire output. This is a CRC/framing corpus for parser unit tests; it is NOT
a safe-to-transmit command list or permission to brute-force WHOOP firmware.

Example:
  python3 tools/whoop5_offline_matrix.py > whoop5_offline_request_matrix.txt
"""
from __future__ import annotations
import itertools
import struct
import zlib

OPCODES = {22: "SEND_HISTORICAL_DATA", 96: "ENTER_HIGH_FREQ_SYNC"}
PAYLOADS = { "empty": b"", "zero": b"\x00", "one": b"\x01", "two_zero": b"\x00\x00" }
SEQUENCES = range(1, 5)


def crc16_header(header: bytes) -> int:
    value = 0xFFFF
    for part in header:
        value ^= part
        for _ in range(8):
            value = (value >> 1) ^ (0xA001 if (value & 1) else 0)
    return value


def frame(opcode: int, sequence: int, payload: bytes) -> bytes:
    if opcode not in OPCODES or sequence not in SEQUENCES or len(payload) > 2:
        raise ValueError("Outside offline allowlist")
    inner = bytes((35, sequence, opcode)) + payload
    inner += bytes((-len(inner)) % 4)
    header = b"\xAA\x01" + struct.pack("<H", len(inner) + 4) + b"\x00\x01"
    return (header + struct.pack("<H", crc16_header(header)) +
            inner + struct.pack("<I", zlib.crc32(inner) & 0xFFFFFFFF))


def verify(packet: bytes) -> bool:
    if len(packet) < 16 or packet[:2] != b"\xAA\x01":
        return False
    return (len(packet) == struct.unpack_from("<H", packet, 2)[0] + 8
            and crc16_header(packet[:6]) == struct.unpack_from("<H", packet, 6)[0]
            and zlib.crc32(packet[8:-4]) & 0xFFFFFFFF ==
            struct.unpack_from("<I", packet, len(packet) - 4)[0])


def main() -> None:
    print("# WHOOP 5 synthetic framing corpus | OFFLINE | NOT TRANSMITTED")
    print("# fields: opcode, sequence, candidate payload, framed length, wire bytes")
    print("# A passing CRC proves framing only. It does not imply firmware support or safety.")
    known = set()
    for opcode, sequence, (name, payload) in itertools.product(OPCODES, SEQUENCES, PAYLOADS.items()):
        packet = frame(opcode, sequence, payload)
        assert verify(packet)
        key = (opcode, sequence, packet)
        if key in known:
            continue
        known.add(key)
        print(f"opcode={opcode:03d} name={OPCODES[opcode]} seq={sequence} "
              f"candidate={name} length={len(packet)} crc=PASS wire={packet.hex().upper()}")
    print(f"# {len(known)} unique CRC-valid synthetic candidates, 0 BLE commands sent")


if __name__ == "__main__":
    main()
