"""Minimal standard 1.16.5 offline-mode client for an isolated loopback test server.

No Forge handshake or mod channel is advertised. This verifies authorized vanilla
interoperability, not encryption/authentication bypass: non-loopback is refused.
"""
import json
import socket
import struct
import zlib


def varint(value):
    out = bytearray()
    while True:
        part = value & 127
        value >>= 7
        out.append(part | (128 if value else 0))
        if not value:
            return bytes(out)


def number(data, offset=0):
    value = 0
    for index in range(5):
        part = data[offset + index]
        value |= (part & 127) << (7 * index)
        if not part & 128:
            return value, offset + index + 1
    raise ValueError("Invalid VarInt")


def string(text):
    data = text.encode("utf-8")
    return varint(len(data)) + data


def verify(port):
    with socket.create_connection(("127.0.0.1", port), timeout=30) as connection:
        compressed = None

        def exact(size):
            out = bytearray()
            while len(out) < size:
                data = connection.recv(size - len(out))
                if not data:
                    raise EOFError("Server closed the connection")
                out += data
            return bytes(out)

        def send(payload):
            if compressed is not None:
                payload = varint(len(payload)) + zlib.compress(payload) if len(payload) >= compressed else b"\0" + payload
            connection.sendall(varint(len(payload)) + payload)

        def receive():
            header = bytearray()
            for _ in range(5):
                header += exact(1)
                if not header[-1] & 128:
                    break
            length, _ = number(header)
            if length > 2097152:
                raise ValueError("Oversized frame")
            payload = exact(length)
            if compressed is not None:
                plain, offset = number(payload)
                payload = zlib.decompress(payload[offset:]) if plain else payload[offset:]
            packet, offset = number(payload)
            return packet, payload[offset:]

        send(varint(0) + varint(754) + string("localhost") + struct.pack(">H", port) + varint(2))
        send(varint(0) + string("ProbeVanilla"))
        logged_in = False
        sent = False
        for _ in range(2000):
            packet, body = receive()
            if not logged_in:
                if packet == 3:
                    compressed, _ = number(body)
                elif packet == 2:
                    logged_in = True
                elif packet == 4:
                    query, _ = number(body)
                    send(varint(2) + varint(query) + b"\0")
                else:
                    raise RuntimeError("Unexpected login packet " + str(packet))
            else:
                if packet == 0x24 and not sent:
                    send(varint(3) + string("/capture status"))
                    sent = True
                elif packet == 0x1F:
                    send(varint(0x10) + body)
                elif packet == 0x0E and (b"buildcapture.capture.status_empty" in body or b"No corners set" in body):
                    return {"vanillaLogin": "PASS", "authorizedCaptureCommand": "PASS", "forgeChannel": "absent"}
        raise RuntimeError("No /capture status response from vanilla session")
