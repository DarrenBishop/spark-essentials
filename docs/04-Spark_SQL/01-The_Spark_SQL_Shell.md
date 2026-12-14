# The Spark SQL Shell

## Objectives
 - Use Spark as a "big data" database

> [!TIP]
> If you are on or have access to the Spark master, you can use
> `spark-sql` by adding `/opt/spark/bin` to your `$PATH`.
>
> Or alternatively, via:
>  - Docker:
>    ```bash
>    docker exec -it <spark-master-container> /opt/spark/bin/spark-sql
>    ```
>  - Docker Compose
>    ```bash
>    docker compose exec <spark-master-service> /opt/spark/bin/spark-sql
>    ```
>  - SSH
>    ```bash
>    ssh <spark-master-host> /opt/spark/bin/spark-sql
>    ```
>    
> For convenience, say in a _Docker Compose_ setting with `direnv`,
> add the following
> ```bash title="$ROOT/.envrc"
> PATH_add bin
> 
> ...
> ```
>
> ```bash title="bin/spark-sql"
> #! /usr/bin/env bash
> 
> exec docker compose exec spark-master /opt/spark/bin/spark-sql
> ```

## SQL 

Universal standard for accessing structured data
Abstraction over DataFrame for engineers familiar with databases

### Support in Spark
 - programmatically in expressions
 - in the Spark shell

### Spark SQL
 - has the concept of _database_, _table_ and _view_
 - allows accessing DataFrames as tables

### DataFrame vs Table
 - identical in terms of storage and partitioning
 - DataFrames can be processed programmatically, tables in SQL

## Spark Tables

Start-up a `spark-sql` session, then create and _use_ a database:

```sql
create database rtjvm;

use rtjvm;
```

### Managed
 - Spark is in charge of the metadata + the data
 - If you drop teh table, you lose the data

```sql
spark-sql (rtjvm)> create table persons(id integer, name string);
Time taken: 0.054 seconds

spark-sql (rtjvm)> select * from persons;
Time taken: 0.041 seconds
```

Note the table is empty; add some rows:

```sql
spark-sql (rtjvm)> insert into persons values (1, "Martin Odersky"), (2, "Matei Zaharia");
Time taken: 0.089 seconds

spark-sql (rtjvm)> select * from flights;
Los Angeles     New York
London  Prague
Time taken: 0.133 seconds, Fetched 2 row(s)
```

Note the table is _Type_ is `MANAGED`:

```sql
spark-sql (rtjvm)> select * from persons;
Time taken: 0.041 seconds
spark-sql (rtjvm)> describe extended persons;
id                      int                                         
name                    string                                      

# Detailed Table Information                                                
Catalog                 spark_catalog                               
Database                rtjvm                                       
Table                   persons                                     
Owner                   spark                                       
Created Time            Mon Dec 14 10:18:26 UTC 2026                        
Last Access             UNKNOWN                                     
Created By              Spark 4.1.1                                 
Type                    MANAGED                                     
Provider                parquet                                     
Location                file:/opt/spark/work-dir/spark-warehouse/rtjvm.db/persons                           
Serde Library           org.apache.hadoop.hive.ql.io.parquet.serde.ParquetHiveSerDe                         
InputFormat             org.apache.hadoop.hive.ql.io.parquet.MapredParquetInputFormat                       
OutputFormat            org.apache.hadoop.hive.ql.io.parquet.MapredParquetOutputFormat                      
Time taken: 0.036 seconds, Fetched 17 row(s)
```

### Unmanaged (External)
 - Spark is in charge of the metadata only
 - If you drop the table, you keep the data

```sql
spark-sql (rtjvm)> create table flights (origin string, destination string)
                 > using csv options (header true, path "/opt/spark-data/flights");
26/12/14 10:21:37 WARN HiveExternalCatalog: Couldn't find corresponding Hive SerDe for data source provider csv. Persisting data source table `spark_catalog`.`rtjvm`.`flights` into Hive metastore in Spark SQL specific format, which is NOT compatible with Hive.
Time taken: 0.05 seconds

spark-sql (rtjvm)> select * from flights;
Time taken: 0.045 seconds
```

Note the table is empty; add some rows:

```sql
spark-sql (rtjvm)> insert into flights values ("Los Angeles", "New York"), ("London", "Prague");
Time taken: 0.085 seconds

spark-sql (rtjvm)> select * from flights;
Los Angeles     New York
London  Prague
Time taken: 0.133 seconds, Fetched 2 row(s)
```

Note the table is _Type_ is `EXTERNAL`:

```sql
spark-sql (rtjvm)> describe extended flights;
origin                  string                                      
destination             string                                      
                                                                    
# Detailed Table Information                                                
Catalog                 spark_catalog                               
Database                rtjvm                                       
Table                   flights                                     
Owner                   spark                                       
Created Time            Mon Dec 14 10:23:23 UTC 2026                        
Last Access             UNKNOWN                                     
Created By              Spark 4.1.1                                 
Type                    EXTERNAL                                    
Provider                csv                                         
Location                file:/opt/spark-data/flights                        
Serde Library           org.apache.hadoop.hive.serde2.lazy.LazySimpleSerDe                          
InputFormat             org.apache.hadoop.mapred.SequenceFileInputFormat                            
OutputFormat            org.apache.hadoop.hive.ql.io.HiveSequenceFileOutputFormat                           
Storage Properties      [header=true]                               
Time taken: 0.039 seconds, Fetched 18 row(s)
```
