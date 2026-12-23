"""
MapReduce word count in plain Python: no frameworks, no cluster.

Book: Chapter 14, "MapReduce". Users write a *map* function that turns input
into intermediate key/value pairs and a *reduce* function that merges all values
for the same key. The framework handles splitting, shuffling, parallelism
and failures.

This file makes every phase explicit, so you can see what Hadoop (and Spark's
reduceByKey) do for you:

    input splits -> MAP -> (combine) -> PARTITION/SHUFFLE -> SORT -> REDUCE -> output

Run:  python src/mapreduce_pure.py data/sample.txt --mappers 3 --reducers 2
"""
import argparse
import re
from collections import defaultdict
from concurrent.futures import ProcessPoolExecutor
from zlib import crc32

WORD_RE = re.compile(r"[a-z0-9']+")
STOP_WORDS = frozenset("a an and the of to in is it for on with as be by or at this that".split())


# ---- 1. MAP: one input record -> many (key, value) pairs -------------------
def map_phase(line, drop_stop_words=False):
    """'The task is DONE' -> [('the', 1), ('task', 1), ('is', 1), ('done', 1)]"""
    words = WORD_RE.findall(line.lower())
    return [(w, 1) for w in words if not (drop_stop_words and w in STOP_WORDS)]


# ---- 1b. COMBINE (optional): a local reduce on each mapper's output ---------
def combine(pairs):
    """Pre-aggregate on the mapper to send less data over the network."""
    local = defaultdict(int)
    for key, value in pairs:
        local[key] += value
    return list(local.items())


# ---- 2. PARTITION: which reducer gets which key ----------------------------
def partition(key, num_reducers):
    """Same key -> same reducer, every time, on every machine.
    (Python's built-in hash() is randomized per process, so use a stable hash.)"""
    return crc32(key.encode("utf-8")) % num_reducers


# ---- 3. SHUFFLE + SORT: group all values by key, per reducer ---------------
def shuffle(mapper_outputs, num_reducers=1):
    """[[(k, v), ...] per mapper] -> [ {k: [v, v, ...]} per reducer ], keys sorted."""
    buckets = [defaultdict(list) for _ in range(num_reducers)]
    for pairs in mapper_outputs:
        for key, value in pairs:
            buckets[partition(key, num_reducers)][key].append(value)
    return [dict(sorted(b.items())) for b in buckets]


# ---- 4. REDUCE: one key + all its values -> result -------------------------
def reduce_phase(key, values):
    return key, sum(values)


def split_input(lines, num_splits):
    """Like HDFS blocks / input splits: divide the input into roughly equal chunks."""
    lines = list(lines)
    size = max(1, -(-len(lines) // max(1, num_splits)))  # ceiling division
    return [lines[i:i + size] for i in range(0, len(lines), size)] or [[]]


def _run_mapper(args):
    split, use_combiner, drop_stop_words = args
    pairs = [kv for line in split for kv in map_phase(line, drop_stop_words)]
    return combine(pairs) if use_combiner else pairs


def word_count(lines, num_mappers=2, num_reducers=2, use_combiner=True,
               drop_stop_words=False, parallel=False):
    """Run the whole pipeline. Returns {word: count}.

    parallel=True runs mappers in separate processes, the single-machine
    equivalent of tasks on different cluster nodes.
    """
    splits = split_input(lines, num_mappers)
    jobs = [(s, use_combiner, drop_stop_words) for s in splits]
    if parallel:
        with ProcessPoolExecutor(max_workers=num_mappers) as pool:
            mapper_outputs = list(pool.map(_run_mapper, jobs))
    else:
        mapper_outputs = [_run_mapper(j) for j in jobs]

    reducer_inputs = shuffle(mapper_outputs, num_reducers)
    result = {}
    for bucket in reducer_inputs:              # each bucket = one reducer task
        for key, values in bucket.items():
            k, v = reduce_phase(key, values)
            result[k] = v
    return result


def shuffle_volume(lines, num_mappers=2, use_combiner=True):
    """How many (key, value) pairs cross the 'network'? Shows why combiners matter."""
    splits = split_input(lines, num_mappers)
    return sum(len(_run_mapper((s, use_combiner, False))) for s in splits)


def top_n(counts, n=10):
    return sorted(counts.items(), key=lambda kv: (-kv[1], kv[0]))[:n]


def main(argv=None):
    p = argparse.ArgumentParser(description="Pure-Python MapReduce word count")
    p.add_argument("path")
    p.add_argument("--mappers", type=int, default=3)
    p.add_argument("--reducers", type=int, default=2)
    p.add_argument("--no-combiner", action="store_true")
    p.add_argument("--drop-stop-words", action="store_true")
    p.add_argument("--top", type=int, default=10)
    args = p.parse_args(argv)
    with open(args.path, encoding="utf-8") as fh:
        lines = fh.read().splitlines()
    counts = word_count(lines, args.mappers, args.reducers, not args.no_combiner,
                        args.drop_stop_words, parallel=True)
    print(f"{len(lines)} lines, {sum(counts.values())} words, {len(counts)} distinct")
    print(f"pairs shuffled: with combiner={shuffle_volume(lines, args.mappers, True)}, "
          f"without={shuffle_volume(lines, args.mappers, False)}")
    for word, n in top_n(counts, args.top):
        print(f"{n:6d}  {word}")


if __name__ == "__main__":
    main()
