#   Deploying Spark Applications on a Cluster

## Objective
 - Learn the anatomy of a Spark cluster
 - Start a Spark application directly on a cluster

## The Anatomy of a Cluster

### Spark Cluster

Typically a Spark cluster comprises multiple (many) nodes; these can
be physical (machines) and/or virtual/logical nodes, depending on the cluster manager.

#### Manager

A set of physical machines are managed by a ***Cluster Manager***; examples:
 - Standalone
 - Yarn
 - Kubernetes
 - plus others

```mermaid
---
config:
  layout: elk
  markdownAutoWrap: false
  elk:
    preset: modelOrder
    considerModelOrder:
      strategy: NODES_AND_EDGES
    forceNodeModelOrder: true
  flowchart:
    curve: linear
    nodeSpacing: 30
    rankSpacing: 100
    useMaxWidth: false
---
flowchart TB
    subgraph M[" "]
        direction TB
        M1(("　"))
        M2(("　"))
        M3(("　"))
        M4(("　"))
        M1 ~~~ M3
        M2 ~~~ M4
    end
    
    subgraph Wo1[" "]
        direction TB
        Wo11(("　"))
        Wo12(("　"))
        Wo13(("　"))
        Wo14(("　"))
        Wo11 ~~~ Wo13
        Wo12 ~~~ Wo14
    end

    subgraph Wo2[" "]
        direction TB
        Wo21(("　"))
        Wo22(("　"))
        Wo23(("　"))
        Wo24(("　"))
        Wo21 ~~~ Wo23
        Wo22 ~~~ Wo24
    end

    subgraph Wo3[" "]
        direction TB
        Wo31(("　"))
        Wo32(("　"))
        Wo33(("　"))
        Wo34(("　"))
        Wo31 ~~~ Wo33
        Wo32 ~~~ Wo34
    end

    M e1@--> Wo3
    M e2@--> Wo1
    M e3@--> Wo2

    classDef manager fill:#a5bfdf,stroke:#2c5795,stroke-width:3px
    classDef worker fill:#b2cf96,stroke:#53823b,stroke-width:3px
    classDef link stroke:#b45f20,stroke-width:5px
    classDef hidden fill:none,stroke:none

    class M manager
    class Wo3,Wo1,Wo2 worker
    class M1,M2,M3,M4 hidden
    class Wo31,Wo32,Wo33,Wo34 hidden
    class Wo11,Wo12,Wo13,Wo14 hidden
    class Wo21,Wo22,Wo23,Wo24 hidden
    class e1,e2,e3 link
```

#### Workers

The nodes that are not the Manager are the ***Worker*** nodes; these will
carry out the work share scheduled to them

### Spark Application

For any deployed Spark Application:
 - One node manages the state of the ~~cluster~~ application; the ***Driver***
 - The other nodes do/share the work; the ***Workers***
 - They communicate via driver/worker processes

```mermaid
---
config:
  layout: elk
  markdownAutoWrap: false
  elk:
    preset: modelOrder
    considerModelOrder:
      strategy: NODES_AND_EDGES
    forceNodeModelOrder: true
  flowchart:
    curve: linear
    nodeSpacing: 45
    rankSpacing: 250
    useMaxWidth: false
---
flowchart TB
    A(("　"))
    B(("　"))
    C(("　"))
    D(("　"))
    E(("　"))
    F(("　"))

    A e1@--> B
    A e2@--> C
    A e3@--> D
    A e4@--> E
    A e5@--> F

    classDef red fill:#e94124,stroke:#af1c10,stroke-width:3px
    classDef yellow fill:#f8dc79,stroke:#dc8e46,stroke-width:3px
    classDef link stroke:#b46124,stroke-width:5px

    class A red
    class B,C,D,E,F yellow
    class e1,e2,e3,e4,e5 link
```

#### Spark Driver

 - Manages the state of the stages/tasks of the application
 - Interfaces with the Cluster Manager

#### Spark Executors

These are the *'workers'* at the (Spark) Application-level i.e. at a
higher-level of abstraction to the (Spark) Cluster-level; they:

 - Run the tasks assigned by the Spark Driver
 - Report their state and results to the Spark Driver

### Deploy Modes

 - Cluster
 - Client
 - Local - runs entirely on the one node i.e. the localhost note
    serves as both the driver and the executor(s). 

#### Cluster Mode

 - The Spark Driver is launched on a (Cluster) Worker node
 - The Cluster Manager is responsible for Spark processes

```mermaid
---
config:
  layout: elk
  markdownAutoWrap: false
  elk:
    preset: modelOrder
    considerModelOrder:
      strategy: NODES_AND_EDGES
    forceNodeModelOrder: true
  flowchart:
    curve: linear
    nodeSpacing: 45
    rankSpacing: 250
    useMaxWidth: false
---
flowchart TB
    subgraph M[" "]
        direction TB
        M1(("　"))
        M2(("　"))
        M3(("　"))
        M4(("　"))
        M1 ~~~ M3
        M2 ~~~ M4
    end
    
    subgraph Wo1[" "]
        direction TB
        Wo11(("　"))
        Wo12(("　"))
        Wo13(("　"))
        Wo14(("　"))
        Wo11 ~~~ Wo13
        Wo12 ~~~ Wo14
    end

    subgraph Wo2[" "]
        direction TB
        Wo21(("　"))
        Wo22(("　"))
        Wo23(("　"))
        Wo24(("　"))
        Wo21 ~~~ Wo23
        Wo22 ~~~ Wo24
    end

    subgraph Wo3[" "]
        direction TB
        Wo31(("　"))
        Wo32(("　"))
        Wo33(("　"))
        Wo34(("　"))
        Wo31 ~~~ Wo33
        Wo32 ~~~ Wo34
    end

    M e1@--> Wo3
    M e2@--> Wo1
    M e3@--> Wo2

    classDef hidden fill:none,stroke:none
    classDef link stroke:#b45f20,stroke-width:5px
    classDef manager fill:#a5bfdf,stroke:#2c5795,stroke-width:3px
    classDef worker fill:#b2cf96,stroke:#53823b,stroke-width:3px
    classDef driver fill:#e94124,stroke:#af1c10,stroke-width:3px
    classDef executor fill:#f8dc79,stroke:#dc8e46,stroke-width:3px
    classDef link stroke:#b46124,stroke-width:5px

    class M manager
    class Wo3,Wo1,Wo2 worker
    class M1,M2,M3,M4 hidden
    class Wo31 driver
    class Wo32,Wo33,Wo34 hidden
    class Wo11,Wo12 executor
    class Wo13,Wo14 hidden
    class Wo21,Wo22,Wo23 executor
    class Wo24 hidden
    class e1,e2,e3 link
```

#### Client Mode

 - The Spark Driver is on the client machine
 - The client is responsible for the Spark processes and state management

```mermaid
---
config:
  layout: elk
  markdownAutoWrap: false
  elk:
    preset: modelOrder
    considerModelOrder:
      strategy: NODES_AND_EDGES
    forceNodeModelOrder: true
  flowchart:
    curve: linear
    nodeSpacing: 45
    rankSpacing: 250
    useMaxWidth: false
    stepNumbers: true
    stepDuration: 0.5
---
flowchart TB
    subgraph C[" "]
        direction TB
        C1(("　"))
        C2(("　"))
        C3(("　"))
        C4(("　"))
        C1 ~~~ C3
        C2 ~~~ C4
    end
    
    subgraph M[" "]
        direction TB
        M1(("　"))
        M2(("　"))
        M3(("　"))
        M4(("　"))
        M1 ~~~ M3
        M2 ~~~ M4
    end

    subgraph Wo3[" "]
        direction TB
        Wo31(("　"))
        Wo32(("　"))
        Wo33(("　"))
        Wo34(("　"))
        Wo31 ~~~ Wo33
        Wo32 ~~~ Wo34
    end

    subgraph Wo2[" "]
        direction TB
        Wo21(("　"))
        Wo22(("　"))
        Wo23(("　"))
        Wo24(("　"))
        Wo21 ~~~ Wo23
        Wo22 ~~~ Wo24
    end
    
    subgraph Wo1[" "]
        direction TB
        Wo11(("　"))
        Wo12(("　"))
        Wo13(("　"))
        Wo14(("　"))
        Wo11 ~~~ Wo13
        Wo12 ~~~ Wo14
    end

    M e1@--> Wo1
    M e2@--> Wo2
    M e3@--> Wo3
    
    C e4@--> M
    
    C e5@--> Wo11
    C e6@--> Wo12
    C e7@--> Wo21
    C e8@--> Wo22
    C e9@--> Wo31
    
    %%e4@{ step: 1, animate: true, animation: slow }
    
    e1@{ step: 2, animate: true, animation: slow }
    e2@{ step: 2, animate: true, animation: slow }
    e3@{ step: 2, animate: true, animation: slow }
    
    e5@{ step: 3, animate: true, animation: slow }
    e6@{ step: 3, animate: true, animation: slow }
    e7@{ step: 3, animate: true, animation: slow }
    e8@{ step: 3, animate: true, animation: slow }
    e9@{ step: 3, animate: true, animation: slow }

    classDef hidden fill:none,stroke:none
    classDef link stroke:#b45f20,stroke-width:5px
    classDef manager fill:#a5bfdf,stroke:#2c5795,stroke-width:3px
    classDef worker fill:#b2cf96,stroke:#53823b,stroke-width:3px
    classDef client fill:#dc8e46,stroke:#b45f20,stroke-width:3px
    classDef driver fill:#e94124,stroke:#af1c10,stroke-width:3px
    classDef executor fill:#f8dc79,stroke:#dc8e46,stroke-width:3px
    classDef work stroke:#b46124,stroke-width:5px
    classDef drive stroke:#dc8e46,stroke-dasharray:8 3,stroke-width:3px

    class M manager
    class Wo3,Wo1,Wo2 worker
    class M1,M2,M3,M4 hidden
    class C client
    class C1,C2,C3 hidden
    class C4 driver
    class Wo31 executor
    class Wo32,Wo33,Wo34 hidden
    class Wo11,Wo12 executor
    class Wo13,Wo14 hidden
    class Wo21,Wo22 executor
    class Wo23,Wo24 hidden
    class e1,e2,e3,e4 work
    class e5,e6,e7,e8,e9 drive
```

#### Local Mode

 - The entire application runs on the same machine

## Deploy a Spark Application

 - Package a JAR
 - Ship the JAR + data on to the cluster (i.e. somewhere accessible to
   all nodes/executors on the clusters)
 - Submit the JAR to Spark
    ```bash title="bin/spark-submit"
    #! /usr/bin/env bash
    
    exec docker compose exec spark-master /opt/spark/bin/spark-submit \
        ${SPARK_MASTER:---master spark://spark-master:7077} ${SPARK_DEPLOY_MODE:---deploy-mode client} \
        "$@"
    ```

> [!TIP]
> Create a JAR artifact in via IntelliJ and use `.../spark-apps` directory bound
> by Docker Compose as the output path i.e.
>
> > `File > Project Structure > Artifcats > + > Other`
>
> ![img.png](intellij_artifacts.png)
>
> This allows you to build an ***Uber JAR*** containing any code in
> submodules you may have created to organise you project e.g. `common`.


> [!TIP]
> Using the local `spark-submit` script and the artifact created via IntelliJ:
>
> ```bash
> spark-submit --master spark://spark-master:7077 --deploy-mode client \
>   --class part6.practical.Deployment \
>   /opt/spark-apps/spark-essentials.jar \
>   /opt/spark-data/movies.json \
>   /opt/spark-data/good-comedies.json
> ```
>
> or just
>
> ```bash
> spark-submit  --class part6.practical.Deployment \
>   /opt/spark-apps/spark-essentials.jar \
>   /opt/spark-data/movies.json \
>   /opt/spark-data/good-comedies.json
> ```