# Lab 14 image: Python 3.11 + Java 17 + PySpark (local mode) + JupyterLab.
#   docker build -t tpsd-ch14 .
#   docker run --rm -it -p 8888:8888 -v "$PWD":/lab tpsd-ch14            # JupyterLab
#   docker run --rm -v "$PWD":/lab tpsd-ch14 python src/wordcount_spark.py data/sample.txt
# bookworm ships openjdk-17 (Spark 3.5 supports Java 8/11/17)
FROM python:3.11-slim-bookworm
RUN apt-get update \
 && apt-get install -y --no-install-recommends openjdk-17-jre-headless procps \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /lab
COPY requirements.txt /tmp/requirements.txt
RUN pip install --no-cache-dir -r /tmp/requirements.txt
ENV PYSPARK_PYTHON=python SPARK_DRIVER_MEMORY=1g
EXPOSE 8888
CMD ["jupyter", "lab", "--ip=0.0.0.0", "--no-browser", "--allow-root", "--ServerApp.token=", "--notebook-dir=/lab"]
