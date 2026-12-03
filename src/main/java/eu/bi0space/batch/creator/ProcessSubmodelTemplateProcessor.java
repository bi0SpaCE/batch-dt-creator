/*
 * Copyright (c) 2024 Fraunhofer IOSB, eine rechtlich nicht selbstaendige
 * Einrichtung der Fraunhofer-Gesellschaft zur Foerderung der angewandten
 * Forschung e.V.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package eu.bi0space.batch.creator;

import static eu.bi0space.template.processing.Constants.CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_ID_SHORT;

import com.google.common.net.MediaType;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.HttpAssetConnectionConfig;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.AsyncOperationMode;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.http.provider.config.HttpOperationProviderConfig;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.DeserializationException;
import de.fraunhofer.iosb.ilt.faaast.service.dataformat.EnvironmentSerializationManager;
import de.fraunhofer.iosb.ilt.faaast.service.model.IdShortPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.SemanticIdPath;
import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.AmbiguousElementException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.ResourceNotFoundException;
import de.fraunhofer.iosb.ilt.faaast.service.model.http.HttpMethod;
import de.fraunhofer.iosb.ilt.faaast.service.model.serialization.DataFormat;
import de.fraunhofer.iosb.ilt.faaast.service.util.EnvironmentHelper;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceBuilder;
import de.fraunhofer.iosb.ilt.faaast.service.util.ReferenceHelper;
import eu.bi0space.aas.templating.context.scope.TemplateContext;
import eu.bi0space.batch.creator.config.ProcessTemplateProcessingConfig;
import eu.bi0space.template.processing.AbstractTemplatingSubmodelTemplateProcessor;
import eu.bi0space.template.processing.Constants;
import eu.bi0space.template.processing.exception.MissingUserInputException;
import eu.bi0space.template.processing.exception.TemplateException;
import eu.bi0space.template.processing.model.AssetConnectionOperationInfo;
import eu.bi0space.template.processing.model.LambdaConnectionOperationInfo;
import eu.bi0space.template.processing.model.OperationInfo;
import eu.bi0space.template.processing.model.TracingData;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.digitaltwin.aas4j.v3.model.AssetAdministrationShell;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.eclipse.digitaltwin.aas4j.v3.model.DataTypeDefXsd;
import org.eclipse.digitaltwin.aas4j.v3.model.Environment;
import org.eclipse.digitaltwin.aas4j.v3.model.OperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.Property;
import org.eclipse.digitaltwin.aas4j.v3.model.Reference;
import org.eclipse.digitaltwin.aas4j.v3.model.Submodel;
import org.eclipse.digitaltwin.aas4j.v3.model.SubmodelElementList;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultBlob;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultOperationVariable;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultProperty;
import org.eclipse.digitaltwin.aas4j.v3.model.impl.DefaultSubmodelElementList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * ...
 */
public class ProcessSubmodelTemplateProcessor extends AbstractTemplatingSubmodelTemplateProcessor<ProcessTemplateProcessingConfig> {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessSubmodelTemplateProcessor.class);

    @Override
    public boolean accept(Submodel submodel) {
        return Objects.nonNull(submodel) && ReferenceHelper.equals(submodel.getSemanticId(), Constants.SMT_PROCESS_SEMANTIC_ID);
    }


    @Override
    public boolean add(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        connectionManager.syncOperations(submodel);
        connectionManager.syncPropertySubscriptions(submodel);
        return false;
    }


    @Override
    public boolean update(Submodel submodel) {
        submodels.put(submodel.getId(), submodel);
        connectionManager.syncPropertySubscriptions(submodel);
        connectionManager.syncOperations(submodel);
        return false;
    }


    @Override
    public boolean delete(Submodel submodel) {
        submodels.remove(submodel.getId());
        connectionManager.delete(submodel.getId());
        return false;
    }


    @Override
    protected Map<IdShortPath, OperationInfo> getMandatoryOperations() {
        return Map.of(
                IdShortPath.builder()
                        .path(Constants.PROCESS_CREATE_BATCH_DT_ID_SHORT)
                        .build(),
                new LambdaConnectionOperationInfo(this::createBatchDTOperation));
    }


    @Override
    protected Map<IdShortPath, OperationInfo> getOptionalOperations() {
        return Map.of(
                IdShortPath.builder()
                        .path(Constants.PROCESS_SERVICES_ID_SHORT)
                        .path(Constants.SERVICE_QR_ID_SHORT)
                        .build(),
                new LambdaConnectionOperationInfo(this::invokeQRService),
                IdShortPath.builder()
                        .path(Constants.PROCESS_SERVICES_ID_SHORT)
                        .path(Constants.SERVICE_SCES_ID_SHORT)
                        .build(),
                new AssetConnectionOperationInfo(this::getSCESConnection),
                IdShortPath.builder()
                        .path(Constants.PROCESS_SERVICES_ID_SHORT)
                        .path(Constants.SERVICE_MFT_ID_SHORT)
                        .build(),
                new LambdaConnectionOperationInfo(this::invokeMFTService));
    }


    private HttpAssetConnectionConfig getSCESConnection(Reference reference) {
        try {
            return HttpAssetConnectionConfig.builder()
                    .baseUrl(config.getScesConfig().endpoint())
                    //.header(ID_PLACEHOLER, ID_PLACEHOLER)
                    .operationProvider(
                            reference,
                            HttpOperationProviderConfig.builder()
                                    .method(HttpMethod.POST.name())
                                    .mode(AsyncOperationMode.ASYNC_AAS)
                                    .path("...") // TODO: config
                                    // TODO maybe in-/output parameter mapping required
                                    .build())
                    .build();
        }
        catch (MalformedURLException e) {
            throw new RuntimeException("failed to register SCES asset connection", e);
        }
    }


    private OperationVariable[] invokeQRService(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 1, found: 0)");
        }
        String batchId = getMandatoryProperty(Constants.SERVICE_QR_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        TypedInMemoryFile tag = generateTag(batchId);
        return new OperationVariable[] {
                new DefaultOperationVariable.Builder()
                        .value(new DefaultBlob.Builder()
                                .idShort(Constants.SERVICE_QR_QR_CODE_ID_SHORT)
                                .contentType(tag.getContentType())
                                .value(tag.getContent())
                                .build())
                        .build()
        };
    }


    private OperationVariable[] invokeMFTService(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 1, found: 0)");
        }
        String batchId = getMandatoryProperty(Constants.SERVICE_MFT_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        try {
            TracingData data = getMFTData(batchId);
        }
        catch (PersistenceException e) {
            throw new TemplateException("error fetching MFT data", e);
        }
        // TODO: convert to AAS model
        throw new UnsupportedOperationException("MFT not yet implemented");
    }


    private TracingData getMFTData(String batchId) throws PersistenceException {
        try {
            URL url = new URI(String.format("%s/batch/%s", config.getMaterialFlowConfig().endpoint(), batchId)).toURL();
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");

            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return mapper.readValue(connection.getInputStream(), TracingData.class);
            }
            else {
                throw new RuntimeException(String.format(
                        "failed to generate tag (reason: %s)",
                        new BufferedReader(new InputStreamReader(connection.getInputStream()))
                                .lines().reduce("", (acc, line) -> acc + line)));
            }
        }
        catch (URISyntaxException | IOException e) {
            throw new RuntimeException(String.format("failed to generate tag (reason: %s)", e.getMessage()), e);
        }
    }


    private OperationVariable[] createBatchDTOperation(Submodel process, OperationVariable[] input, OperationVariable[] inoutput) {
        if (Objects.isNull(input) || input.length == 0) {
            throw new IllegalArgumentException("missing input arguments (expected: 3, found: 0)");
        }
        String batchId = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_BATCH_ID_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Instant start = parseDateTime(getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_START_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        Instant end = parseDateTime(getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_END_ID_SHORT, DataTypeDefXsd.DATE_TIME, input).getValue());
        double outputAmount = Double.parseDouble(getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_AMOUNT_ID_SHORT, DataTypeDefXsd.DOUBLE, input).getValue());
        String outputUnit = getMandatoryProperty(Constants.PROCESS_CREATE_BATCH_DT_OUTPUT_UNIT_ID_SHORT, DataTypeDefXsd.STRING, input).getValue();
        Map<Reference, String> userProvidedPropertyValues = userProvidedPropertiesFromAas(
                getMandatoryElement(CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_ID_SHORT, input, DefaultSubmodelElementList.class));
        SubmodelElementList parameterUserProvidedProperty = getMandatoryElement(CREATE_ARGUMENT_USER_PROVIDED_PROPERTIES_ID_SHORT, inoutput, SubmodelElementList.class);
        try {
            Environment template = instantiateBatchTemplate(process.getId(), start, end, outputAmount, outputUnit, userProvidedPropertyValues);
            save(template, serviceContext);
            Submodel batchSubmodel = template.getSubmodels().stream()
                    .filter(x -> ReferenceHelper.equals(x.getSemanticId(), Constants.SMT_BATCH_SEMANTIC_ID))
                    .findFirst()
                    .get();
            AssetAdministrationShell aas = findParent(process.getId());
            aas.getSubmodels().add(ReferenceBuilder.forSubmodel(batchSubmodel));
            serviceContext.getPersistence().save(aas);
            return new OperationVariable[] {
                    new DefaultOperationVariable.Builder()
                            .value(new DefaultProperty.Builder()
                                    .idShort(Constants.PROCESS_CREATE_BATCH_DT_BATCH_ENDPOINT_ID_SHORT)
                                    .value(getSubmodelEndpoint(batchSubmodel.getId()))
                                    .build())
                            .build()
            };
        }
        catch (MissingUserInputException e) {
            parameterUserProvidedProperty.setValue(userProvidedPropertiesAsAas(e.getUserProvidedProperties()));
            throw e;
        }
        catch (AmbiguousElementException | DeserializationException | ResourceNotFoundException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: error instantiating batch template",
                    process.getId()), e);
        }
        catch (PersistenceException e) {
            throw new RuntimeException(String.format("Failed to create batch (processId: %s, reason: unable to add new submodel to AAS",
                    process.getId()), e);
        }
    }


    private Environment instantiateBatchTemplate(
                                                 String processSubmodelId,
                                                 Instant start,
                                                 Instant end,
                                                 double outputAmount,
                                                 String outputUnit,
                                                 Map<Reference, String> userProvidedPropertyValues)
            throws AmbiguousElementException, DeserializationException, ResourceNotFoundException {
        // get batch SM
        Submodel processSubmodel = submodels.get(processSubmodelId);
        Blob batchTemplate = SemanticIdPath.builder()
                // TODO kind-of-bug: if two blobs exist (e.g., batch/dpp template), and both have no idShort, one is selected at random
                //      nowhere along the SemanticIdPath - EnvironmentHelper - ReferenceHelper line is checked if idShort == null
                .semanticId(Constants.PROCESS_BATCH_DT_TEMPLATE_SEMANTIC_ID)
                .build()
                .resolveUnique(processSubmodel, Blob.class);
        Environment template = EnvironmentSerializationManager
                .deserializerFor(DataFormat.forContentType(MediaType.parse(batchTemplate.getContentType())))
                .read(new ByteArrayInputStream(batchTemplate.getValue()))
                .getEnvironment();
        // identify batch submodel
        List<Submodel> batchSubmodels = template.getSubmodels().stream()
                .filter(x -> ReferenceHelper.equals(x.getSemanticId(), Constants.SMT_BATCH_SEMANTIC_ID))
                .toList();
        if (batchSubmodels.size() != 1) {
            throw new TemplateException(String.format("batch DT template must contain exactly one submodel with semanticId '%s' (actual: %d)",
                    ReferenceHelper.asString(Constants.SMT_BATCH_SEMANTIC_ID),
                    batchSubmodels.size()));
        }
        Submodel batchSubmodel = batchSubmodels.getFirst();
        // set batch metadata
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), Constants.BATCH_START_ID_SHORT), batchSubmodel, Property.class)
                .setValue(DateTimeFormatter.ISO_INSTANT.format(start));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), Constants.BATCH_END_ID_SHORT), batchSubmodel, Property.class)
                .setValue(DateTimeFormatter.ISO_INSTANT.format(end));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), Constants.BATCH_OUTPUT_AMOUNT_ID_SHORT), batchSubmodel, Property.class)
                .setValue(Double.toString(outputAmount));
        EnvironmentHelper.resolve(ReferenceBuilder.forSubmodel(batchSubmodel.getId(), Constants.BATCH_OUTPUT_UNIT_ID_SHORT), batchSubmodel, Property.class)
                .setValue(outputUnit);
        // TODO batchSubmodel was null, is it allowed to just pass the batchSubmodel in this stage?
        TemplateContext templateContext = TemplateContext.builder()
                .process(processSubmodel)
                .batch(batchSubmodel)
                .build();
        return instantiateTemplate(templateContext, template, start, end, userProvidedPropertyValues);
    }

}
