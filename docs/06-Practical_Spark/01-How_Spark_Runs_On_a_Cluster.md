# How Spark Runs On a Cluster

## Execution Terminology

> [!IMPORTANT]
> A <u>job</u> has <u>stages</u>, and a stage has <u>tasks</u>.

A task is the smallest unit of computation that Spark can run at any one time.  

One node runs one task, at one time; therefore many nodes can run many tasks
in parallel, i.e. at massive scale.

### Stage

A set of parallelizable computations between *shuffles*

### Task

A unit of computation, per partition


### The DAG

Directed Acyclic Graph of RDD dependencies

## Example

### Spark Shell Usage

```scala worksheet
scala> case class PowerNumericOps[N](n: N)(implicit N: Numeric[N]) {
     |   def ^^ (pow: N): N = N.fromInt(math.pow(N.toDouble(n), N.toDouble(pow)).toInt)
     | }
class PowerNumericOps

scala> implicit def toPowerNumericOps[N: Numeric](n: N): PowerNumericOps[N] = PowerNumericOps(n)
warning: 1 feature warning; for details, enable `:setting -feature` or `:replay -feature`
def toPowerNumericOps[N](n: N)(implicit evidence$1: Numeric[N]): PowerNumericOps[N]

scala> val rdd1 = sc.parallelize(1 to 10^^6)
val rdd1: org.apache.spark.rdd.RDD[Int] = ParallelCollectionRDD[0] at parallelize at <console>:1

scala> rdd1.count()
val res0: Long = 1000000

scala> val rdd2 = rdd1.map(_ * 2)
val rdd2: org.apache.spark.rdd.RDD[Int] = MapPartitionsRDD[1] at map at <console>:1

scala> rdd2.count()
val res1: Long = 1000000

scala> val rdd3 = rdd1.repartition(23)
val rdd3: org.apache.spark.rdd.RDD[Int] = MapPartitionsRDD[5] at repartition at <console>:1

scala> rdd3.count()
val res2: Long = 1000000

scala> val ds1 = spark.range(1, 1000000)
val ds1: org.apache.spark.sql.Dataset[Long] = [id: bigint]

scala> ds1.explain()
== Physical Plan ==
*(1) Range (1, 1000000, step=1, splits=3)



scala> ds1.show()
+---+
| id|
+---+
|  1|
|  2|
|  3|
|  4|
|  5|
|  6|
|  7|
|  8|
|  9|
| 10|
| 11|
| 12|
| 13|
| 14|
| 15|
| 16|
| 17|
| 18|
| 19|
| 20|
+---+
only showing top 20 rows

scala> val ds2 = spark.range(1, 100000000, 2)
val ds2: org.apache.spark.sql.Dataset[Long] = [id: bigint]

scala> val ds3 = ds1.repartition(7)
val ds3: org.apache.spark.sql.Dataset[Long] = [id: bigint]

scala> ds3.explain()
== Physical Plan ==
AdaptiveSparkPlan isFinalPlan=false
+- Exchange RoundRobinPartitioning(7), REPARTITION_BY_NUM, [plan_id=22]
   +- Range (1, 1000000, step=1, splits=3)



scala> val ds4 = ds2.repartition(9)
val ds4: org.apache.spark.sql.Dataset[Long] = [id: bigint]

scala> val ds5 = ds3.selectExpr("id * 5 as id")
val ds5: org.apache.spark.sql.DataFrame = [id: bigint]

scala> val joined = ds5.join(ds4, "id")
val joined: org.apache.spark.sql.DataFrame = [id: bigint]

scala> val sum = joined.selectExpr("sum(id)")
val sum: org.apache.spark.sql.DataFrame = [sum(id): bigint]

scala> sum.explain()
== Physical Plan ==
AdaptiveSparkPlan isFinalPlan=false
+- HashAggregate(keys=[], functions=[sum(id#12L)])
   +- Exchange SinglePartition, ENSURE_REQUIREMENTS, [plan_id=64]
      +- HashAggregate(keys=[], functions=[partial_sum(id#12L)])
         +- Project [id#12L]
            +- BroadcastHashJoin [id#12L], [id#5L], Inner, BuildLeft, false
               :- BroadcastExchange HashedRelationBroadcastMode(List(input[0, bigint, false]),false), [plan_id=59]
               :  +- Project [(id#0L * 5) AS id#12L]
               :     +- Exchange RoundRobinPartitioning(7), REPARTITION_BY_NUM, [plan_id=50]
               :        +- Range (1, 1000000, step=1, splits=3)
               +- Exchange RoundRobinPartitioning(9), REPARTITION_BY_NUM, [plan_id=53]
                  +- Range (1, 100000000, step=2, splits=3)



scala> sum.show()
+-------------+                                                                 
|      sum(id)|
+-------------+
|1250000000000|
+-------------+


scala>
```

### Spark Shell UI

#### The Jobs UI

We can see there are jobs triggered by all the RDD (`rddN`) actions,
as well as the Dataset (`dsN`) actions:

![img.png](ui_jobs.png)

Jobs 4 - 8 are the Dataset actions.

Jobs 4 and 5 are stages ending with a shuffle caused by the `repartition` calls:  

![img_1.png](ui_job_4.png)
![img_2.png](ui_job_5.png)

Jobs 6 and 7 are stages ending with a shuffle in preparation for the `join` call:  

![img_3.png](ui_job_6.png)
![img_4.png](ui_job_7.png)

Jobs 8 is a stage ending with a shuffle in caused by the `sum` aggregation:  

![img_5.png](ui_job_8.png)

## Takeaways

 - Use `spark-shell` for an interactive Spark REPL
 - Suse Spark UI to investigate, debug and track jobs
 - The anatomy of Spark jobs
   - **stage** = all computations in between two shuffles
   - **task** = unit of computation per partition
   -  the **DAG** = teh graph of RDD dependencies
 - Query Plans
     - as above:
       ```scala worksheet
        scala> sum.explain()
        == Physical Plan ==
        AdaptiveSparkPlan isFinalPlan=false
        +- HashAggregate(keys=[], functions=[sum(id#12L)])
           +- Exchange SinglePartition, ENSURE_REQUIREMENTS, [plan_id=64]
              +- HashAggregate(keys=[], functions=[partial_sum(id#12L)])
                 +- Project [id#12L]
                    +- BroadcastHashJoin [id#12L], [id#5L], Inner, BuildLeft, false
                       :- BroadcastExchange HashedRelationBroadcastMode(List(input[0, bigint, false]),false), [plan_id=59]
                       :  +- Project [(id#0L * 5) AS id#12L]
                       :     +- Exchange RoundRobinPartitioning(7), REPARTITION_BY_NUM, [plan_id=50]
                       :        +- Range (1, 1000000, step=1, splits=3)
                       +- Exchange RoundRobinPartitioning(9), REPARTITION_BY_NUM, [plan_id=53]
                          +- Range (1, 100000000, step=2, splits=3)
       ```
