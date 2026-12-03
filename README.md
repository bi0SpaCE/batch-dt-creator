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

The artifact and all its bi0SpaCE dependencies are published as public packages to [GitHub Packages](https://github.com/orgs/bi0SpaCE/packages), e.g. [common-fa3st-template-processing](https://github.com/bi0SpaCE/common-fa3st-template-processing) and the DPP/AAS templating engines. Because Maven ignores repositories declared in dependency POMs, add the bi0SpaCE registry to your `pom.xml` — the wildcard URL resolves all packages of the organization, including transitive ones:

```xml
<repositories>
	<repository>
		<id>github</id>
		<url>https://maven.pkg.github.com/bi0space/*</url>
		<snapshots>
			<enabled>true</enabled>
		</snapshots>
	</repository>
</repositories>
```

GitHub Packages requires authentication, even for public packages. Create a [personal access token](https://github.com/settings/tokens) with the `read:packages` scope and add the credentials to the `<servers>` section of your `~/.m2/settings.xml` (the server `id` must match the repository `id` above):

```xml
<servers>
	<server>
		<id>github</id>
		<username>YOUR_GITHUB_USERNAME</username>
		<password>YOUR_PERSONAL_ACCESS_TOKEN</password>
	</server>
</servers>
```

Then add the dependency to your project:

```xml
<dependency>
	<groupId>eu.bi0space</groupId>
	<artifactId>batch-dt-creator</artifactId>
	<version>0.5.0-SNAPSHOT</version>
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

### JSON config file

Alternatively, the processor can be declared in a FA³ST Service JSON config file:

```json
{
	"core": {
		"requestHandlerThreadPoolSize": 2
	},
	"endpoints": [
		{
			"@class": "de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpoint",
			"hostname": "http://localhost",
			"port": 8080
		}
	],
	"persistence": {
		"@class": "de.fraunhofer.iosb.ilt.faaast.service.persistence.memory.PersistenceInMemory"
	},
	"fileStorage": {
		"@class": "de.fraunhofer.iosb.ilt.faaast.service.filestorage.memory.FileStorageInMemory"
	},
	"messageBus": {
		"@class": "de.fraunhofer.iosb.ilt.faaast.service.messagebus.internal.MessageBusInternal"
	},
	"submodelTemplateProcessors": [
		{
			"@class": "eu.bi0space.batch.creator.ProcessSubmodelTemplateProcessor",
			"dataCollectionConfig": {
				"restEndpoint": "http://localhost:5002",
				"mqttEndpoint": "tcp://localhost:1883"
			},
			"digitalTaggingConfig": {
				"endpoint": "http://localhost:5003"
			},
			"materialFlowConfig": {
				"endpoint": "http://localhost:5001"
			},
			"scesConfig": {
				"endpoint": "http://localhost:5004"
			}
		}
	]
}
```

Note that `@class` refers to the processor class (`ProcessSubmodelTemplateProcessor`), from which FA³ST resolves the matching config class.

Start the FA³ST Service Starter with the config file and your model:

```sh
java -jar starter-{version}.jar --config config.json --model model.aasx
```

## Build

The build resolves `common-fa3st-template-processing` and its transitive dependencies (e.g. `dpp-templating-engine`) from GitHub Packages, which requires authentication (see above for how to create the token). This repository's `pom.xml` declares the registry with the id `bi0space-packages`, so you need a matching `<server>` entry in your `~/.m2/settings.xml`:

```xml
<servers>
	<server>
		<id>bi0space-packages</id>
		<username>YOUR_GITHUB_USERNAME</username>
		<password>YOUR_PERSONAL_ACCESS_TOKEN</password>
	</server>
</servers>
```

```bash
mvn clean install
```
