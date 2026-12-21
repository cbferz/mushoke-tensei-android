"""Lossless transport for the signed full APK. Regenerate landscape strips locally, keep all other bytes."""
import argparse
import hashlib
import pathlib
import struct
import tempfile
import zipfile


STRIPS = 16 * 32
STRIP_BYTES = 4 * 4096 * 128
MIN_SIZE = 1 << 30


def copy(source, output, size, digest):
    while size > 0:
        data = source.read(min(size, 1 << 20))
        if not data:
            raise ValueError("Truncated input")
        output.write(data)
        digest.update(data)
        size -= len(data)


def land_offsets(apk):
    ranges = []
    with zipfile.ZipFile(apk) as archive, apk.open("rb") as src:
        for index in range(STRIPS):
            item = archive.getinfo(f"assets/routes/{index // 32}_{index % 32}.land")
            if item.compress_type != zipfile.ZIP_STORED or item.file_size != STRIP_BYTES:
                raise ValueError(f"Bad terrain strip {index}")
            src.seek(item.header_offset + 26)
            name, extra = struct.unpack("<HH", src.read(4))
            start = src.tell() + name + extra
            ranges.append((start, index))
        tracks = [archive.getinfo(f"assets/score/{i}.ogg") for i in range(42)]
        size = sum(t.file_size for t in tracks)
        if any(t.compress_type != zipfile.ZIP_STORED or t.file_size < 16384 for t in tracks) or size > 70000000:
            raise ValueError("Check Ogg Vorbis payload")
        if any(n.endswith(".wav") for n in archive.namelist()):
            raise ValueError("Raw PCM present in APK")
        print(f"42 streamed tracks: {size} bytes, 16 landscapes: {STRIPS * STRIP_BYTES} bytes")
        for bank in range(6):
            for band in range(8):
                item = archive.getinfo(f"assets/flares/{bank}_{band}.flare")
                if item.file_size != 1 << 19 or item.compress_type != zipfile.ZIP_STORED:
                    raise ValueError(f"Bad effects asset {item.filename}")
    return sorted(ranges)


def pack(apk, target):
    size = apk.stat().st_size
    if size < MIN_SIZE:
        raise ValueError("Missing full offline content")
    ranges = land_offsets(apk)
    digest = hashlib.sha256()
    with apk.open("rb") as src, target.open("xb") as out:
        out.write(b"AV21")
        for start, index in ranges:
            length = start - src.tell()
            out.write(struct.pack("<QI", length, index))
            copy(src, out, length, digest)
            digest.update(src.read(STRIP_BYTES))
        copy(src, out, size - src.tell(), digest)
        out.write(digest.digest())
    print(f"Full APK: {size} bytes, SHA-256 {digest.hexdigest()}")


def restore(transfer, routes, target):
    if target.exists():
        raise FileExistsError(target)
    digest = hashlib.sha256()
    with tempfile.TemporaryDirectory(dir=target.parent) as tmp, transfer.open("rb") as src:
        if src.read(4) != b"AV21":
            raise ValueError("Unknown format")
        output = pathlib.Path(tmp) / "game.apk"
        remaining = set(range(STRIPS))
        with output.open("wb") as out:
            for _ in range(STRIPS):
                length, index = struct.unpack("<QI", src.read(12))
                remaining.remove(index)
                copy(src, out, length, digest)
                with (routes / f"{index // 32}_{index % 32}.land").open("rb") as strip:
                    copy(strip, out, STRIP_BYTES, digest)
            copy(src, out, transfer.stat().st_size - src.tell() - 32, digest)
            if src.read(32) != digest.digest():
                raise ValueError("APK checksum mismatch. Check routes revision and JDK.")
        print(f"Restored {output.stat().st_size} bytes, SHA-256 {digest.hexdigest()}")
        output.rename(target)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source", type=pathlib.Path)
    cli.add_argument("target", type=pathlib.Path)
    cli.add_argument("--routes", type=pathlib.Path, help="restore using this folder of generated landscape strips")
    args = cli.parse_args()
    if args.routes:
        restore(args.source, args.routes, args.target)
    else:
        pack(args.source, args.target)
