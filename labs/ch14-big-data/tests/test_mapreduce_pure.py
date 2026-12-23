from collections import Counter
from pathlib import Path

import pytest

from mapreduce_pure import (combine, map_phase, partition, reduce_phase, shuffle, shuffle_volume,
                            split_input, top_n, word_count)

SAMPLE = Path(__file__).resolve().parent.parent / "data" / "sample.txt"
LINES = ["The task is DONE", "the task is late", "Done is better than perfect"]


def reference_count(lines):
    """Single-machine answer to compare against: no MapReduce at all."""
    import re
    return Counter(w for line in lines for w in re.findall(r"[a-z0-9']+", line.lower()))


def test_map_emits_one_pair_per_word_lowercased():
    assert map_phase("The task is DONE") == [("the", 1), ("task", 1), ("is", 1), ("done", 1)]


def test_map_can_drop_stop_words():
    assert map_phase("The task is DONE", drop_stop_words=True) == [("task", 1), ("done", 1)]


def test_combine_pre_aggregates_locally():
    assert sorted(combine([("a", 1), ("b", 1), ("a", 1)])) == [("a", 2), ("b", 1)]


def test_partition_is_stable_and_in_range():
    assert partition("task", 4) == partition("task", 4)
    assert all(0 <= partition(w, 3) < 3 for w in ["a", "b", "zebra", "überall"])


def test_shuffle_groups_values_by_key_and_never_splits_a_key():
    mapper_outputs = [[("a", 1), ("b", 1)], [("a", 1), ("c", 1)], [("a", 1)]]
    buckets = shuffle(mapper_outputs, num_reducers=2)
    merged = {}
    for b in buckets:
        for k, v in b.items():
            assert k not in merged, "a key must go to exactly one reducer"
            merged[k] = v
    assert merged == {"a": [1, 1, 1], "b": [1], "c": [1]}
    for b in buckets:
        assert list(b) == sorted(b), "keys arrive at a reducer sorted"


def test_reduce_sums():
    assert reduce_phase("task", [1, 1, 3]) == ("task", 5)


def test_split_input_covers_every_line_once():
    lines = [str(i) for i in range(10)]
    splits = split_input(lines, 3)
    assert len(splits) == 3
    assert [x for s in splits for x in s] == lines


@pytest.mark.parametrize("mappers,reducers,combiner", [(1, 1, False), (2, 3, True), (5, 2, False), (10, 4, True)])
def test_word_count_matches_reference_for_any_topology(mappers, reducers, combiner):
    assert word_count(LINES, mappers, reducers, combiner) == reference_count(LINES)


def test_parallel_mappers_give_the_same_answer():
    lines = SAMPLE.read_text(encoding="utf-8").splitlines()
    assert word_count(lines, 3, 2, parallel=True) == reference_count(lines)


def test_combiner_reduces_shuffle_volume():
    lines = SAMPLE.read_text(encoding="utf-8").splitlines()
    assert shuffle_volume(lines, 3, use_combiner=True) < shuffle_volume(lines, 3, use_combiner=False)


def test_top_n_orders_by_count_then_word():
    assert top_n({"b": 2, "a": 2, "c": 5}, 2) == [("c", 5), ("a", 2)]


def test_empty_input():
    assert word_count([], 3, 2) == {}
