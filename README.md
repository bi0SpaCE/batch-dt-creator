# batch-dt-creator

Library for the [FA³ST Service](https://github.com/FraunhoferIOSB/FAAAST-Service), part of [bi0SpaCE](https://bi0space.eu).
It contains the `ProcessSubmodelTemplateProcessor` which handles bi0SpaCE *Process* Digital Twins and creates *Batch* Digital Twins from them.

Given a Process DT, the processor exposes its operations (e.g. `CreateBatchDT`, QR/tagging and tracing services) and, on `CreateBatchDT`,
instantiates the batch template stored in the process submodel, fills in the batch metadata, links the new batch submodel to the AAS,
and returns the batch endpoint:

```
Process DT (AAS)
   |
   |-- [CreateBatchDT(batchId, start, end, ...)]
   |
   v
batch-dt-creator
   |
   |  instantiate batch template
   v
Batch DT  --->  endpoint of new batch submodel
```

## Usage

Add the dependency to your project:

```xml
<dependency>
    <groupId>eu.bi0space</groupId>
    <artifactId>batch-dt-creator</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Then register the processor in your FA³ST Service configuration:

```java
Service service = new Service(
        new ServiceConfig.Builder()
                .core(new CoreConfig.Builder().build())
                .persistence(new PersistenceInMemoryConfig())
                .fileStorage(new FileStorageInMemoryConfig())
                .endpoint(HttpEndpointConfig.builder()
                        .hostname("http://localhost")
                        .port(8080)
                        .build())
                .messageBus(new MessageBusInternalConfig())
                .submodelTemplateProcessor(ProcessTemplateProcessingConfig.builder()
                        .dataCollectionConfig(DCOFConfig.builder()
                                .restEndpoint("http://localhost:5002")
                                .mqttEndpoint("tcp://localhost:1883")
                                .build())
                        .digitalTaggingConfig(DigitalTaggingConfig.builder()
                                .endpoint("http://localhost:5003")
                                .build())
                        .materialFlowConfig(MFTConfig.builder()
                                .endpoint("http://localhost:5001")
                                .build())
                        .scesConfig(SCESConfig.builder()
                                .endpoint("http://localhost:5004")
                                .build())
                        .build())
                .build());
service.start();
```

The processor automatically detects submodels with the bi0SpaCE Process semanticId when the AAS environment is loaded into the service.

## Build

```bash
mvn clean install
```
