"""
The same word count, in Spark: first with the RDD API (closest to MapReduce),
then with the DataFrame API (how you would write it today).

Book: Chapter 14, "Spark". RDDs are read-only, partitioned collections that
can be rebuilt if a partition is lost, which makes Spark much faster than
Hadoop MapReduce for iterative work.

Run:  python src/wordcount_spark.py data/sample.txt
      (or: spark-submit src/wordcount_spark.py data/sample.txt)
"""
import re
import sys

from pyspark.sql import SparkSession
from pyspark.sql import functions as F


def spark_session(app="tpsd-ch14"):
    return (SparkSession.builder.appName(app).master("local[*]")
            .config("spark.sql.shuffle.partitions", "4")     # small data -> few partitions
            .config("spark.ui.showConsoleProgress", "false")
            .getOrCreate())


def wordcount_rdd(spark, path):
    lines = spark.sparkContext.textFile(path, minPartitions=3)    # input splits
    counts = (lines
              .flatMap(lambda line: re.findall(r"[a-z0-9']+", line.lower()))  # MAP: line -> words
              .map(lambda w: (w, 1))                                # (key, value)
              .reduceByKey(lambda a, b: a + b))                     # COMBINE + SHUFFLE + REDUCE
    return counts.sortBy(lambda kv: (-kv[1], kv[0]))


def wordcount_df(spark, path):
    df = spark.read.text(path)
    words = df.select(F.explode(F.split(F.lower("value"), r"[^a-z0-9']+")).alias("word"))
    return (words.where(F.col("word") != "")
            .groupBy("word").count()
            .orderBy(F.desc("count"), "word"))


def main(path):
    spark = spark_session()
    spark.sparkContext.setLogLevel("WARN")
    print("== RDD API ==")
    rdd = wordcount_rdd(spark, path)
    print("partitions after reduceByKey:", rdd.getNumPartitions())
    for word, n in rdd.take(10):
        print(f"{n:6d}  {word}")

    print("\n== DataFrame API ==")
    df = wordcount_df(spark, path)
    df.show(10, truncate=False)
    print("Physical plan (look for HashAggregate -> Exchange (the shuffle) -> HashAggregate):")
    df.explain()
    spark.stop()


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "data/sample.txt")
