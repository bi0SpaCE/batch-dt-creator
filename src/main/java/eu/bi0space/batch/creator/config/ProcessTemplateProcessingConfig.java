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
package eu.bi0space.batch.creator.config;

import eu.bi0space.batch.creator.ProcessSubmodelTemplateProcessor;
import eu.bi0space.template.processing.config.AbstractTemplateProcessingConfig;
import eu.bi0space.template.processing.config.DCOFConfig;
import eu.bi0space.template.processing.config.DigitalTaggingConfig;
import eu.bi0space.template.processing.config.MFTConfig;
import eu.bi0space.template.processing.config.SCESConfig;
import java.util.Objects;


/**
 * Configuration class for {@link ProcessTemplateProcessingConfig}.
 */
public class ProcessTemplateProcessingConfig extends AbstractTemplateProcessingConfig<ProcessSubmodelTemplateProcessor> {

    private DCOFConfig dataCollectionConfig;
    private DigitalTaggingConfig digitalTaggingConfig;
    private MFTConfig materialFlowConfig;
    private SCESConfig scesConfig;

    public DCOFConfig getDataCollectionConfig() {
        return dataCollectionConfig;
    }


    public void setDataCollectionConfig(DCOFConfig dataCollectionConfig) {
        this.dataCollectionConfig = dataCollectionConfig;
    }


    public DigitalTaggingConfig getDigitalTaggingConfig() {
        return digitalTaggingConfig;
    }


    public void setDigitalTaggingConfig(DigitalTaggingConfig digitalTaggingConfig) {
        this.digitalTaggingConfig = digitalTaggingConfig;
    }


    public MFTConfig getMaterialFlowConfig() {
        return materialFlowConfig;
    }


    public void setMaterialFlowConfig(MFTConfig materialFlowConfig) {
        this.materialFlowConfig = materialFlowConfig;
    }


    public SCESConfig getScesConfig() {
        return scesConfig;
    }


    public void setScesConfig(SCESConfig scesConfig) {
        this.scesConfig = scesConfig;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ProcessTemplateProcessingConfig other = (ProcessTemplateProcessingConfig) o;
        return super.equals(o)
                && Objects.equals(dataCollectionConfig, other.dataCollectionConfig)
                && Objects.equals(digitalTaggingConfig, other.digitalTaggingConfig)
                && Objects.equals(materialFlowConfig, other.materialFlowConfig)
                && Objects.equals(scesConfig, other.scesConfig);
    }


    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), dataCollectionConfig, digitalTaggingConfig, materialFlowConfig, scesConfig);
    }


    public static Builder builder() {
        return new Builder();
    }

    public static class Builder extends AbstractBuilder<ProcessSubmodelTemplateProcessor, ProcessTemplateProcessingConfig, Builder> {

        private Builder() {}


        @Override
        protected ProcessTemplateProcessingConfig newBuildingInstance() {
            return new ProcessTemplateProcessingConfig();
        }


        @Override
        protected Builder getSelf() {
            return this;
        }


        public Builder dataCollectionConfig(DCOFConfig dataCollectionConfig) {
            getBuildingInstance().setDataCollectionConfig(dataCollectionConfig);
            return getSelf();
        }


        public Builder digitalTaggingConfig(DigitalTaggingConfig digitalTaggingConfig) {
            getBuildingInstance().setDigitalTaggingConfig(digitalTaggingConfig);
            return getSelf();
        }


        public Builder materialFlowConfig(MFTConfig materialFlowConfig) {
            getBuildingInstance().setMaterialFlowConfig(materialFlowConfig);
            return getSelf();
        }


        public Builder scesConfig(SCESConfig scesConfig) {
            getBuildingInstance().setScesConfig(scesConfig);
            return getSelf();
        }
    }
}
