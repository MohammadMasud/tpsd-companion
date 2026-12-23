# Lab 14: Big Data with MapReduce, Spark and Parquet

## Book chapter and sections
**Chapter 14: Big Data Analytics** (pp. 200–207): *Big Data Application Systems* (storage, computing, distribution), *Hadoop*, *HDFS*, *MapReduce*, *Spark*, *NoSQL Database*, *Columnar Database*, *HBase*, *Hive*, *Cassandra*, *MongoDB*, and *Orchestrations* (Flume, Sqoop, Oozie).

The book's framing: algorithms and architectures that work on small data "would be completely on its knees" when the volume, rate and variety of data change. Big Data systems answer this with **distributed storage**, **parallel computation** that scales by adding nodes *without changing the programming model*, and **economy of scale** on commodity hardware. Chapter 18 adds the counterweight: don't reach for a Hadoop cluster when a few terabytes of structured data would do.

## Learning goals
- Explain the MapReduce model (map, combine, partition and shuffle, sort, reduce) by implementing it yourself
- Run the same job in Spark (RDD and DataFrame APIs) and find the shuffle in the physical plan
- Analyze a realistic **tasks and events** dataset with Spark DataFrames, Spark SQL, joins and window functions
- Measure why **columnar** formats (Parquet) beat CSV for analytics: size, column pruning and partition pruning
- Map the 2010s Hadoop ecosystem from the book onto what teams use today

## Prerequisites
- **Part 1 (pure Python):** Python 3.10 or later. No Spark, no Java.
- **Parts 2–4 (Spark):** *either* Docker (recommended; the image bundles Java 17 and PySpark) *or* Python 3.10–3.12 plus Java 17 (or 11 or 21), then `pip install -r requirements.txt`.
- About 2 GB of free RAM for Spark local mode.

## How to run
```bash
cd labs/ch14-big-data

# Part 1: pure Python MapReduce + tests (fast, no Spark)
pip install -r requirements-test.txt
pytest -q                                            # 18 tests
python src/mapreduce_pure.py data/sample.txt --mappers 3 --reducers 2

# Parts 2-4: Spark, via Docker
docker build -t tpsd-ch14 .
docker run --rm -v "$PWD":/lab tpsd-ch14 python src/wordcount_spark.py data/sample.txt
docker run --rm -v "$PWD":/lab tpsd-ch14 python src/generate_data.py --tasks 100000
docker run --rm -v "$PWD":/lab tpsd-ch14 python src/analyze_spark.py data/generated
docker run --rm -it -p 8888:8888 -v "$PWD":/lab tpsd-ch14        # JupyterLab on http://localhost:8888
#   then open notebooks/ch14-big-data.ipynb

# ...or without Docker (Java 17 installed)
pip install -r requirements.txt
python src/wordcount_spark.py data/sample.txt
```

| File | What it shows |
|---|---|
| `src/mapreduce_pure.py` | map, combine, partition, shuffle, reduce as plain functions, with mappers in parallel processes |
| `src/wordcount_spark.py` | the same job with `reduceByKey` (RDD) and `groupBy().count()` (DataFrame), plus `explain()` |
| `src/generate_data.py` | deterministic synthetic `tasks.csv` and `events.csv` (CREATED, STATUS_CHANGED, COMMENTED, DUE_DATE_CHANGED) |
| `src/analyze_spark.py` | status counts, overdue rate, cycle time (join), Spark SQL with window functions, CSV vs Parquet |
| `notebooks/ch14-big-data.ipynb` | all of the above, step by step |

## From the book's Hadoop ecosystem to today
| Book (Hadoop era) | Role | In this lab | Modern equivalents |
|---|---|---|---|
| **HDFS** | distributed, replicated file storage (NameNode for metadata, DataNodes for blocks) | local folder `data/`, with `split_input()` standing in for blocks | object storage: Amazon S3, Azure ADLS Gen2, Google Cloud Storage |
| **MapReduce** | batch processing: map, shuffle, reduce | `mapreduce_pure.py` | Spark, Flink, Beam, Dataflow, or SQL engines |
| **YARN** | cluster resource manager | `local[*]` (all cores of your laptop) | Kubernetes, Databricks, EMR, Dataproc |
| **Spark** | in-memory distributed computing on RDDs | `wordcount_spark.py`, `analyze_spark.py` | still Spark (Databricks, EMR, Glue, Synapse), plus Polars and DuckDB for single-node data |
| **Hive** | SQL over files in distributed storage | `createOrReplaceTempView` + `spark.sql` | Spark SQL, Trino/Presto, Athena, BigQuery, Snowflake. Table formats: Iceberg, Delta Lake, Hudi |
| **HBase** | random, real-time read/write on huge tables (Bigtable-like) | (not covered) | Google Bigtable, DynamoDB, HBase on EMR |
| **Cassandra** | masterless wide-column store, tunable consistency | (CAP/BASE in Lab 13) | Cassandra and ScyllaDB, Amazon Keyspaces, Azure Cosmos DB |
| **MongoDB** | document database | Lab 13 | MongoDB Atlas, DocumentDB, Cosmos DB |
| **Columnar / Parquet / ORC / Avro** | storage formats for analytics | Parquet vs CSV in Part 4 | Parquet everywhere. Iceberg or Delta tables on top. Arrow in memory |
| **Impala** | low-latency SQL on Hadoop | (not covered) | Trino, StarRocks, ClickHouse, DuckDB |
| **Sqoop** | bulk copy RDBMS to Hadoop | `generate_data.py` "exports" the OLTP `tasks` table | CDC with Debezium, AWS DMS, Fivetran or Airbyte |
| **Flume** | collect and move log or event streams | `events.csv` plays the event stream | Kafka (with Kafka Connect), Kinesis, Pub/Sub, Fluent Bit or Vector for logs |
| **Oozie** | workflow scheduler (DAGs of jobs) | you, running scripts in order | Apache Airflow, Dagster, Prefect, AWS Step Functions |

## Exercises

### 1. Trace a MapReduce job by hand
Run `python src/mapreduce_pure.py data/sample.txt --mappers 3 --reducers 2`. Then, in a Python shell, call `split_input`, `map_phase`, `combine`, `shuffle` and `reduce_phase` one at a time on the first three lines.
**Acceptance criteria:** you can show which reducer receives the key `data` and why (`partition()`), and you can explain why Python's built-in `hash()` would be a bug here.

### 2. Make the combiner matter
Compare `shuffle_volume` with and without the combiner on `data/sample.txt`, and then on 50,000 lines (concatenate the generated task titles).
**Acceptance criteria:** a short table of pairs shuffled. Explain in two sentences why the shuffle is the bottleneck on a real cluster, and why a combiner works for `sum` but not for `average` without changes. Then add `average_word_length_by_first_letter()` with a correct combiner, and a test for it.

### 3. Spark agrees with you
Run `src/wordcount_spark.py`. In the `explain()` output, find the `Exchange` (the shuffle) and the two `HashAggregate` steps (partial and final, which is Spark's combiner).
**Acceptance criteria:** the top-10 from Spark matches the pure-Python top-10. Paste the physical plan into your notes with the shuffle highlighted.

### 4. Analyze the task events
Run `src/analyze_spark.py` (or notebook section 3). Then add three analyses, using the DataFrame API for one and Spark SQL for the others:
1. The share of tasks per priority that bounced back from IN_PROGRESS to TODO at least once
2. The median number of comments on overdue tasks vs on-time tasks
3. The weekday on which tasks are most often created
**Acceptance criteria:** each analysis has a one-line business conclusion that the product owner could act on, for example "HIGH priority tasks bounce 2x more often".

### 5. Columnar vs row storage
Look at the "CSV vs Parquet" output. Then:
1. Re-run with `--tasks 500000` and record the sizes and query times.
2. Find `PartitionFilters` and `ReadSchema` in the Parquet plan.
3. Write the tasks DataFrame as Parquet partitioned by `status`, and query only `DONE` tasks.
**Acceptance criteria:** a table of size and time for CSV vs Parquet at two data sizes. Explain the book's Facebook example ("country of every user") in terms of what you measured. Name one workload where Parquet is the **wrong** choice (hint: frequent single-row updates, like the OLTP capstone).

### 6. Should we even use Spark? (Chapter 18)
The capstone has, generously, 50,000 users with 1,000 tasks each. Estimate the size of the tasks table in GB, then argue for or against Spark compared with PostgreSQL (Lab 13) or DuckDB on one machine.
**Acceptance criteria:** the estimate is shown with its arithmetic, and the recommendation cites Chapter 18's warning about overselling non-functional requirements.

## Use your agent
1. *"Explain the physical plan below line by line for a junior developer. Mark the shuffle and say how many partitions it produces: (paste `df.explain()` output)."*
2. *"Add a function to `mapreduce_pure.py` that computes average word length per first letter, using a combiner that is mathematically correct. Write the pytest test first."*
3. *"Rewrite this PySpark DataFrame code as Spark SQL, and this SQL as DataFrame code. Keep the results identical, and add an assertion that proves it."*
4. *"My Spark job runs out of memory on 2 GB of CSV in local mode. Here's the code and the error. List likely causes in order of probability, with how to confirm each."*

## Review the agent's output
- [ ] Does it call `.collect()` or `.toPandas()` on a big DataFrame? That pulls everything into the driver. Prefer aggregations, `.show()` or `.take(n)`.
- [ ] Does it use Python UDFs where built-in `pyspark.sql.functions` would do? Built-ins run in the JVM and are much faster.
- [ ] Did it rely on `inferSchema=True` for production code? Prefer explicit schemas.
- [ ] Are the results **verified** against a simple reference (as the tests do for word count)? Distributed code that runs is not automatically correct.
- [ ] Did it hardcode `local[*]` or file paths that won't work on a cluster or in object storage?
- [ ] Is the combiner logic associative and commutative? If not, results change with the number of mappers.
- [ ] Did it suggest a heavyweight tool (Hadoop, Kafka, a cluster) for a small problem? Ask what the data volume really is.

## Reflection questions
1. The book says the scaling should be "a matter of adding more processing nodes … while keeping the programming model unchanged". Where in this lab did the programming model stay the same while the topology changed?
2. HDFS moves computation to the data ("keeping data next to the processor"). Modern cloud setups separate storage (S3) from compute. What changed to make that acceptable?
3. Why is the shuffle the most expensive part of almost every distributed job?
4. Your agent offers to "speed things up" by caching every DataFrame. When does `cache()` help, and when does it hurt?
5. When would you **not** use Spark for the Task Manager's analytics?
