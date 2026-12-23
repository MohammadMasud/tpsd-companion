"""
Analyze the generated tasks and events with Spark DataFrames and Spark SQL,
then compare row-oriented CSV with columnar Parquet.

Book: Chapter 14, "Big Data computing" (Spark), "Columnar Database" (read only
the columns you need), and storage formats (Avro, Parquet, ORC).

    python src/generate_data.py --tasks 100000          # once
    python src/analyze_spark.py data/generated
"""
import os
import shutil
import sys
import time

from pyspark.sql import SparkSession
from pyspark.sql import functions as F
from pyspark.sql.types import (DateType, IntegerType, LongType, StringType, StructField,
                               StructType, TimestampType)

TASK_SCHEMA = StructType([
    StructField("task_id", LongType()), StructField("user_id", IntegerType()),
    StructField("title", StringType()), StructField("description_length", IntegerType()),
    StructField("priority", StringType()), StructField("status", StringType()),
    StructField("created_at", TimestampType()), StructField("due_date", DateType()),
    StructField("completed_at", TimestampType()),
])
EVENT_SCHEMA = StructType([
    StructField("event_id", LongType()), StructField("task_id", LongType()),
    StructField("user_id", IntegerType()), StructField("event_type", StringType()),
    StructField("from_status", StringType()), StructField("to_status", StringType()),
    StructField("ts", TimestampType()),
])


def spark_session():
    return (SparkSession.builder.appName("tpsd-ch14-analyze").master("local[*]")
            .config("spark.sql.shuffle.partitions", "8")
            .config("spark.driver.memory", os.environ.get("SPARK_DRIVER_MEMORY", "1g"))
            .config("spark.ui.showConsoleProgress", "false")
            .getOrCreate())


def load(spark, data_dir):
    # Always give an explicit schema in production: inferSchema reads the data twice
    # and can guess wrong.
    tasks = spark.read.csv(f"{data_dir}/tasks.csv", header=True, schema=TASK_SCHEMA)
    events = spark.read.csv(f"{data_dir}/events.csv", header=True, schema=EVENT_SCHEMA)
    return tasks, events


def dataframe_analysis(tasks, events):
    print("== 1. Status counts (DataFrame API) ==")
    tasks.groupBy("status").count().orderBy("status").show()

    print("== 2. Overdue rate by priority: completed after due date, or still open past due ==")
    as_of = F.lit("2026-01-01").cast("date")
    overdue = (F.when(F.col("due_date").isNull(), None)
               .when(F.col("completed_at").isNotNull(), F.to_date("completed_at") > F.col("due_date"))
               .otherwise(F.col("due_date") < as_of))
    (tasks.withColumn("overdue", overdue.cast("int"))
          .groupBy("priority")
          .agg(F.count("*").alias("tasks"), F.round(F.avg("overdue") * 100, 1).alias("overdue_pct"))
          .orderBy("priority").show())

    print("== 3. Cycle time: hours from CREATED to final DONE (join of two DataFrames) ==")
    created = events.where("event_type = 'CREATED'").select("task_id", F.col("ts").alias("created_ts"))
    done = (events.where("event_type = 'STATUS_CHANGED' AND to_status = 'DONE'")
                  .groupBy("task_id").agg(F.max("ts").alias("done_ts")))
    cycle = (created.join(done, "task_id")
             .withColumn("hours", (F.unix_timestamp("done_ts") - F.unix_timestamp("created_ts")) / 3600))
    cycle.select(F.round(F.avg("hours"), 1).alias("avg_hours"),
                 F.round(F.expr("percentile_approx(hours, 0.5)"), 1).alias("p50_hours"),
                 F.round(F.expr("percentile_approx(hours, 0.95)"), 1).alias("p95_hours")).show()


def sql_analysis(spark, tasks, events):
    tasks.createOrReplaceTempView("tasks")      # like a Hive table over files
    events.createOrReplaceTempView("events")

    print("== 4. Spark SQL: most active users by events per task ==")
    spark.sql("""
        SELECT e.user_id, COUNT(*) AS events, COUNT(DISTINCT e.task_id) AS tasks,
               ROUND(COUNT(*) / COUNT(DISTINCT e.task_id), 2) AS events_per_task
        FROM events e
        GROUP BY e.user_id
        ORDER BY events DESC
        LIMIT 5
    """).show()

    print("== 5. Spark SQL: tasks that bounced back (DONE path went IN_PROGRESS -> TODO) ==")
    spark.sql("""
        SELECT COUNT(DISTINCT task_id) AS bounced_tasks
        FROM events
        WHERE event_type = 'STATUS_CHANGED' AND from_status = 'IN_PROGRESS' AND to_status = 'TODO'
    """).show()

    print("== 6. Spark SQL window function: each user's busiest month ==")
    spark.sql("""
        WITH monthly AS (
          SELECT user_id, date_trunc('month', created_at) AS month, COUNT(*) AS created
          FROM tasks GROUP BY user_id, date_trunc('month', created_at)
        )
        SELECT user_id, month, created FROM (
          SELECT *, ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY created DESC, month) AS rn
          FROM monthly
        ) WHERE rn = 1 ORDER BY created DESC LIMIT 5
    """).show(truncate=False)


def dir_size(path):
    if os.path.isfile(path):
        return os.path.getsize(path)
    return sum(os.path.getsize(os.path.join(r, f)) for r, _, fs in os.walk(path) for f in fs)


def timed(fn):
    start = time.perf_counter()
    result = fn()
    return result, time.perf_counter() - start


def csv_vs_parquet(spark, data_dir, events):
    out = f"{data_dir}/events_parquet"
    shutil.rmtree(out, ignore_errors=True)
    # Partition the files by event_type: queries filtering on it skip whole folders
    # (the same idea as SQL table partitioning in Lab 13).
    events.write.partitionBy("event_type").parquet(out)

    csv_bytes, pq_bytes = dir_size(f"{data_dir}/events.csv"), dir_size(out)
    print("== 7. Storage: CSV vs Parquet ==")
    print(f"CSV     : {csv_bytes / 1e6:8.1f} MB")
    print(f"Parquet : {pq_bytes / 1e6:8.1f} MB  ({csv_bytes / max(pq_bytes, 1):.1f}x smaller; columnar + compressed)")

    csv_df = spark.read.csv(f"{data_dir}/events.csv", header=True, schema=EVENT_SCHEMA)
    pq_df = spark.read.parquet(out)

    def query(df):
        return (df.where("event_type = 'STATUS_CHANGED'")
                  .groupBy("to_status").agg(F.countDistinct("task_id").alias("tasks"))
                  .collect())

    # warm up the JVM once so the comparison is fairer
    query(csv_df)
    r1, t_csv = timed(lambda: query(csv_df))
    r2, t_pq = timed(lambda: query(pq_df))
    assert sorted(r1) == sorted(r2), "both formats must give the same answer"
    print(f"Query time CSV: {t_csv:.2f}s   Parquet: {t_pq:.2f}s")
    print("Parquet plan: note PartitionFilters (folders skipped) and ReadSchema (only 2 columns read):")
    (pq_df.where("event_type = 'STATUS_CHANGED'")
          .groupBy("to_status").agg(F.countDistinct("task_id"))
          .explain())
    return {"csv_bytes": csv_bytes, "parquet_bytes": pq_bytes, "csv_s": t_csv, "parquet_s": t_pq}


def main(data_dir="data/generated"):
    if not os.path.exists(f"{data_dir}/tasks.csv"):
        sys.exit(f"{data_dir}/tasks.csv not found. Run: python src/generate_data.py --out {data_dir}")
    spark = spark_session()
    spark.sparkContext.setLogLevel("WARN")
    tasks, events = load(spark, data_dir)
    print(f"tasks: {tasks.count():,}  events: {events.count():,}")
    dataframe_analysis(tasks, events)
    sql_analysis(spark, tasks, events)
    csv_vs_parquet(spark, data_dir, events)
    spark.stop()


if __name__ == "__main__":
    main(*(sys.argv[1:2]))
