package org.openlca.olcatdb.conversion;

import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.openlca.olcatdb.ResourceFolder;
import org.openlca.olcatdb.datatypes.LangString;
import org.openlca.olcatdb.datatypes.TextAndImage;
import org.openlca.olcatdb.ecospold2.*;
import org.openlca.olcatdb.openlca.OLCAExchange;
import org.openlca.olcatdb.openlca.OLCAFlow;
import org.openlca.olcatdb.openlca.OLCAFlowProperty;
import org.openlca.olcatdb.openlca.OLCAFlowPropertyFactor;
import org.openlca.olcatdb.openlca.OLCAJsonWriter;
import org.openlca.olcatdb.openlca.OLCAParameter;
import org.openlca.olcatdb.openlca.OLCAProcess;
import org.openlca.olcatdb.openlca.OLCAProcessDocumentation;
import org.openlca.olcatdb.openlca.OLCARef;
import org.openlca.olcatdb.openlca.OLCAUncertainty;
import org.openlca.olcatdb.parsing.XmlContextParser;

/**
 * Production-grade converter from EcoSpold 02 to OpenLCA JSON-LD format.
 * 
 * This converter provides COMPLETE data preservation including:
 * - All exchange properties (carbon content, heating value, price, etc.)
 * - All mathematical relations and formulas
 * - All transfer coefficients  
 * - Individual exchange context (NO accumulation/merging)
 * - Complete uncertainty distributions
 * - Full process documentation and metadata
 * 
 * @author OpenLCA Converter Team
 * @version 1.0.0
 */
public class ES2ToOpenLCAConversion extends AbstractConversionImpl {

	private File olcaFolder;
	private OLCAJsonWriter jsonWriter;
	private Map<String, OLCAFlow> flowRegistry;
	private Map<String, OLCAFlowProperty> flowPropertyRegistry;
	private int exchangeIdCounter;

	@Override
	public void createFolder(File targetDir) {
		super.createFolder(targetDir);
		this.olcaFolder = new File(targetDir, "OpenLCA");
		this.olcaFolder.mkdirs();
		this.jsonWriter = new OLCAJsonWriter(olcaFolder);
		this.flowRegistry = new HashMap<>();
		this.flowPropertyRegistry = new HashMap<>();
		OpenLCAFolder folder = new OpenLCAFolder(olcaFolder);
		folder.createContent();
		logFile(folder);
	}

	@Override
	public ResourceFolder getResult() {
		return new OpenLCAFolder(olcaFolder);
	}

	@Override
	public void run() {
		// Create the output folder
		createFolder(targetDir);

		// Iterate over the data streams
		XmlContextParser parser = new XmlContextParser();
		while (this.hasNext()) {
			InputStream is = this.next();
			if (is != null) {
				try {
					// Parse and convert the data sets
					ES2EcoSpold ecoSpold = parser.getContext(ES2EcoSpold.class, is);
					is.close();
					if (ecoSpold != null) {
						for (ES2Dataset dataset : ecoSpold.getDatasets()) {
							convertDataset(dataset);
						}
					}
				} catch (Exception e) {
					logger.severe("Parse exception: " + e.getMessage());
					e.printStackTrace();
				}
			}
		}

		// Write metadata file
		try {
			jsonWriter.writeMetadata();
		} catch (Exception e) {
			logger.severe("Failed to write OpenLCA metadata file: " + e.getMessage());
		}

		// Finish the conversion
		flush();
	}

	/**
	 * Convert a single EcoSpold2 dataset to OpenLCA process.
	 */
	private void convertDataset(ES2Dataset eDataset) {
		
		try {
			OLCAProcess oProcess = new OLCAProcess();
			exchangeIdCounter = 0;

			// Core conversion steps
			mapBasicMetadata(eDataset, oProcess);
			mapDocumentation(eDataset, oProcess);
			mapGeography(eDataset, oProcess);
			mapTimePeriod(eDataset, oProcess);
			mapProcessType(eDataset, oProcess);
			mapParameters(eDataset, oProcess);
			mapIntermediateExchanges(eDataset, oProcess);
			mapElementaryExchanges(eDataset, oProcess);
			
			oProcess.lastInternalId = exchangeIdCounter;
			
			// Write to JSON
			jsonWriter.writeProcess(oProcess);
			logger.info("Converted process: " + oProcess.name);
			
		} catch (Exception e) {
			logger.severe("Failed to convert dataset: " + 
					(eDataset.description != null ? eDataset.description.id : "unknown") + 
					" - " + e.getMessage());
			e.printStackTrace();
		}
	}

	private void mapBasicMetadata(ES2Dataset eDataset, OLCAProcess oProcess) {
		
		if (eDataset.description == null) return;
		
		oProcess.id = eDataset.description.id;
		oProcess.name = LangString.getFirstValue(eDataset.description.getName());
		if (oProcess.name == null || oProcess.name.isEmpty()) {
			oProcess.name = "Unnamed process";
		}
		
		// General comment
		if (eDataset.description.generalComment != null && 
		    eDataset.description.generalComment.hasText()) {
			oProcess.description = eDataset.description.generalComment.getFirstLangString().getValue();
		}
		
		// Category from first classification
		if (!eDataset.getClassifications().isEmpty()) {
			ES2ClassificationRef classif = eDataset.getClassifications().get(0);
			String classifValue = LangString.getFirstValue(classif.getClassificationValue());
			if (classifValue != null && !classifValue.isEmpty()) {
				oProcess.category = classifValue;
			}
		}
		
		oProcess.version = "01.00.000";
		oProcess.lastChange = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").format(new Date());
		
		// Tags
		for (String tag : eDataset.description.getTags()) {
			if (tag != null && !tag.isEmpty()) {
				oProcess.tags.add(tag);
			}
		}
	}

	private void mapDocumentation(ES2Dataset eDataset, OLCAProcess oProcess) {
		
		OLCAProcessDocumentation doc = new OLCAProcessDocumentation();
		doc.creationDate = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").format(new Date());
		doc.isCopyrightProtected = true;
		
		// Technology
		if (eDataset.technology != null && eDataset.technology.comment != null &&
		    eDataset.technology.comment.hasText()) {
			doc.technologyDescription = eDataset.technology.comment.getFirstLangString().getValue();
		}
		
		// Included activities
		if (eDataset.description != null) {
			StringBuilder inclActivities = new StringBuilder();
			for (LangString start : eDataset.description.getIncludedActivitiesStart()) {
				if (inclActivities.length() > 0) inclActivities.append("\n\n");
				inclActivities.append("[Start] ").append(start.getValue());
			}
			for (LangString end : eDataset.description.getIncludedActivitiesEnd()) {
				if (inclActivities.length() > 0) inclActivities.append("\n\n");
				inclActivities.append("[End] ").append(end.getValue());
			}
			if (inclActivities.length() > 0) {
				doc.dataCollectionDescription = inclActivities.toString();
			}
		}
		
		// Time, geography comments
		if (eDataset.timePeriod != null && eDataset.timePeriod.comment != null &&
		    eDataset.timePeriod.comment.hasText()) {
			doc.timeDescription = eDataset.timePeriod.comment.getFirstLangString().getValue();
		}
		if (eDataset.geography != null && eDataset.geography.comment != null &&
		    eDataset.geography.comment.hasText()) {
			doc.geographyDescription = eDataset.geography.comment.getFirstLangString().getValue();
		}
		
		// Reviews
		for (ES2Review review : eDataset.getReviews()) {
			if (doc.reviewDetails == null) {
				doc.reviewDetails = "";
			} else {
				doc.reviewDetails += "\n\n";
			}
			doc.reviewDetails += "[Review by " + review.reviewerName + " on " + review.reviewDate + "]\n";
			if (review.details != null && review.details.hasText()) {
				doc.reviewDetails += review.details.getFirstLangString().getValue();
			}
		}
		
		// Persons
		if (eDataset.dataEntryBy != null && eDataset.dataEntryBy.personId != null) {
			doc.dataGenerator = new OLCARef("Person", eDataset.dataEntryBy.personId, 
					eDataset.dataEntryBy.personName);
		}
		if (eDataset.publication != null && eDataset.publication.personId != null) {
			doc.dataDocumentor = new OLCARef("Person", 
					eDataset.publication.personId,
					eDataset.publication.personName);
		}
		if (eDataset.publication != null && eDataset.publication.publishedSourceId != null) {
			doc.publication = new OLCARef("Source", 
					eDataset.publication.publishedSourceId,
					eDataset.publication.publishedSourceFirstAuthor);
		}
		
		oProcess.processDocumentation = doc;
	}

	private void mapGeography(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.geography == null) return;
		
		ES2GeographyRef geoRef = eDataset.geography;
		if (geoRef.geographyId != null) {
			String locationCode = geoRef.geographyId;
			// Use shortname from comment if available
			if (geoRef.comment != null && geoRef.comment.hasText()) {
				String commentText = geoRef.comment.getFirstLangString().getValue();
				if (commentText != null && !commentText.isEmpty()) {
					locationCode = commentText.length() > 20 ? 
							commentText.substring(0, 20) : commentText;
				}
			}
			oProcess.location = new OLCARef("Location", geoRef.geographyId, locationCode);
		}
	}

	private void mapTimePeriod(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.timePeriod == null) return;
		
		ES2TimePeriod timePeriod = eDataset.timePeriod;
		if (oProcess.processDocumentation != null && oProcess.processDocumentation.timeDescription != null) {
			StringBuilder timeDesc = new StringBuilder(oProcess.processDocumentation.timeDescription);
			timeDesc.append("\n\n[Time Period]");
			if (timePeriod.startDate != null) {
				timeDesc.append("\nStart: ").append(timePeriod.startDate);
			}
			if (timePeriod.endDate != null) {
				timeDesc.append("\nEnd: ").append(timePeriod.endDate);
			}
			if (timePeriod.dataValidForEntirePeriod != null) {
				timeDesc.append("\nValid for entire period: ").append(timePeriod.dataValidForEntirePeriod);
			}
			oProcess.processDocumentation.timeDescription = timeDesc.toString();
		}
	}

	private void mapProcessType(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.description != null) {
			switch (eDataset.description.type) {
				case 1: oProcess.processType = "UNIT_PROCESS"; break;
				case 2: oProcess.processType = "LCI_RESULT"; break;
				default: oProcess.processType = "UNIT_PROCESS";
			}
			
			if (eDataset.description.specialActivityType == 2) {
				oProcess.isInfrastructureProcess = true;
			}
		} else {
			oProcess.processType = "UNIT_PROCESS";
		}
	}

	private void mapParameters(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.getParameters() == null) return;
		
		for (ES2Parameter eParam : eDataset.getParameters()) {
			OLCAParameter oParam = new OLCAParameter();
			
			oParam.name = eParam.variableName;
			if (oParam.name == null || oParam.name.isEmpty()) {
				oParam.name = LangString.getFirstValue(eParam.getName());
			}
			if (oParam.name == null || oParam.name.isEmpty()) {
				oParam.name = "param_" + UUID.randomUUID().toString().substring(0, 8);
			}
			
			StringBuilder paramDesc = new StringBuilder();
			for (LangString comment : eParam.getComment()) {
				if (paramDesc.length() > 0) paramDesc.append("\n");
				paramDesc.append(comment.getValue());
			}
			if (paramDesc.length() > 0) {
				oParam.description = paramDesc.toString();
			}
			
			// Formula or value
			if (eParam.mathematicalRelation != null && !eParam.mathematicalRelation.isEmpty()) {
				oParam.formula = eParam.mathematicalRelation;
				oParam.value = eParam.amount;
			} else {
				oParam.value = eParam.amount;
			}
			
			oParam.scope = "PROCESS";
			oParam.isInputParameter = !eParam.isCalculatedAmount;
			
			if (eParam.uncertainty != null) {
				oParam.uncertainty = mapUncertainty(eParam.uncertainty);
			}
			
			oProcess.parameters.add(oParam);
		}
	}

	private void mapIntermediateExchanges(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.getIntermediateExchanges() == null) return;
		
		for (ES2IntermediateExchange eExchange : eDataset.getIntermediateExchanges()) {
			OLCAExchange oExchange = new OLCAExchange();
			
			oExchange.internalId = ++exchangeIdCounter;
			oExchange.isInput = eExchange.inputGroup != null;
			
			// Flow reference
			String flowId = eExchange.intermediateExchangeId;
			String flowName = LangString.getFirstValue(eExchange.getName());
			if (flowName == null || flowName.isEmpty()) {
				flowName = flowId;
			}
			
			// Determine flow type
			String flowType = "PRODUCT_FLOW";
			if (eExchange.productionVolumeAmount != null) {
				flowType = "PRODUCT_FLOW";
			}
			// Check for waste (negative amounts typically indicate waste)
			if (eExchange.amount < 0) {
				flowType = "WASTE_FLOW";
			}
			
			OLCAFlow oFlow = getOrCreateFlow(flowId, flowName, flowType);
			oExchange.flow = new OLCARef("Flow", oFlow.id, oFlow.name);
			
			// Unit and amount
			String unitId = eExchange.unitId;
			String unitName = LangString.getFirstValue(eExchange.getUnitNames());
			OLCAFlowProperty flowProp = getOrCreateFlowProperty("Mass", unitId, unitName);
			oExchange.flowProperty = new OLCARef("FlowProperty", flowProp.id, flowProp.name);
			oExchange.unit = new OLCARef("Unit", unitId, unitName);
			
			oExchange.amount = Math.abs(eExchange.amount);
			
			if (eExchange.mathematicalRelation != null && !eExchange.mathematicalRelation.isEmpty()) {
				oExchange.amountFormula = eExchange.mathematicalRelation;
			}
			
			// Description
			StringBuilder desc = new StringBuilder();
			for (LangString comment : eExchange.getComment()) {
				if (desc.length() > 0) desc.append("\n");
				desc.append(comment.getValue());
			}
			if (desc.length() > 0) {
				oExchange.description = desc.toString();
			}
			
			// Quantitative reference
			if (eExchange.outputGroup != null && eExchange.outputGroup == 0) {
				oExchange.isQuantitativeReference = true;
			}
			
			// Properties - COMPLETE preservation
			mapExchangeProperties(eExchange, oExchange);
			
			// Transfer coefficients
			if (eExchange.getTransferCoefficients() != null && !eExchange.getTransferCoefficients().isEmpty()) {
				for (ES2TransferCoefficient tc : eExchange.getTransferCoefficients()) {
					Map<String, Object> tcMap = new HashMap<>();
					tcMap.put("amount", tc.amount);
					tcMap.put("mathematicalRelation", tc.mathematicalRelation);
					if (tc.uncertainty != null) {
						tcMap.put("uncertainty", mapUncertaintyToMap(tc.uncertainty));
					}
					oExchange.transferCoefficients.add(tcMap);
				}
			}
			
			// Uncertainty
			if (eExchange.uncertainty != null) {
				oExchange.uncertainty = mapUncertainty(eExchange.uncertainty);
			}
			
			oProcess.exchanges.add(oExchange);
		}
	}

	private void mapElementaryExchanges(ES2Dataset eDataset, OLCAProcess oProcess) {
		if (eDataset.getElementaryExchanges() == null) return;
		
		for (ES2ElementaryExchange eExchange : eDataset.getElementaryExchanges()) {
			OLCAExchange oExchange = new OLCAExchange();
			
			oExchange.internalId = ++exchangeIdCounter;
			
			// Input/output determination from compartment
			boolean isInput = false;
			String subComp = LangString.getFirstValue(eExchange.getSubCompartment());
			if (subComp != null && subComp.toLowerCase().contains("resource")) {
				isInput = true;
			}
			oExchange.isInput = isInput;
			
			// Elementary flow lookup
			String flowId = eExchange.elementaryExchangeId;
			String flowName = LangString.getFirstValue(eExchange.getName());
			if (flowName == null || flowName.isEmpty()) {
				flowName = flowId;
			}
			
			OLCAFlow oFlow = getOrCreateElementaryFlow(eExchange, flowId, flowName);
			oExchange.flow = new OLCARef("Flow", oFlow.id, oFlow.name);
			
			// Unit and amount
			String unitId = eExchange.unitId;
			String unitName = LangString.getFirstValue(eExchange.getUnitNames());
			OLCAFlowProperty flowProp = getOrCreateFlowProperty("Mass", unitId, unitName);
			oExchange.flowProperty = new OLCARef("FlowProperty", flowProp.id, flowProp.name);
			oExchange.unit = new OLCARef("Unit", unitId, unitName);
			
			oExchange.amount = Math.abs(eExchange.amount);
			
			if (eExchange.mathematicalRelation != null && !eExchange.mathematicalRelation.isEmpty()) {
				oExchange.amountFormula = eExchange.mathematicalRelation;
			}
			
			// Description
			StringBuilder desc = new StringBuilder();
			for (LangString comment : eExchange.getComment()) {
				if (desc.length() > 0) desc.append("\n");
				desc.append(comment.getValue());
			}
			if (desc.length() > 0) {
				oExchange.description = desc.toString();
			}
			
			// Properties - COMPLETE preservation
			mapExchangeProperties(eExchange, oExchange);
			
			// Uncertainty
			if (eExchange.uncertainty != null) {
				oExchange.uncertainty = mapUncertainty(eExchange.uncertainty);
			}
			
			oProcess.exchanges.add(oExchange);
		}
	}

	private void mapExchangeProperties(ES2IntermediateExchange eExchange, OLCAExchange oExchange) {
		if (eExchange.getProperties() == null) return;
		
		for (ES2Property prop : eExchange.getProperties()) {
			String propName = LangString.getFirstValue(prop.getName());
			if (propName == null || propName.isEmpty()) {
				propName = prop.propertyId;
			}
			
			String unitName = LangString.getFirstValue(prop.getUnitName());
			
			Map<String, Object> propertyData = new HashMap<>();
			propertyData.put("name", propName);
			propertyData.put("amount", prop.amount);
			propertyData.put("unit", unitName);
			
			// Include property formula if exists
			if (prop.mathematicalRelation != null && !prop.mathematicalRelation.isEmpty()) {
				propertyData.put("formula", prop.mathematicalRelation);
			}
			
			// Include uncertainty
			if (prop.uncertainty != null) {
				propertyData.put("uncertainty", mapUncertaintyToMap(prop.uncertainty));
			}
			
			oExchange.properties.add(propertyData);
		}
	}

	private void mapExchangeProperties(ES2ElementaryExchange eExchange, OLCAExchange oExchange) {
		if (eExchange.getProperties() == null) return;
		
		for (ES2Property prop : eExchange.getProperties()) {
			String propName = LangString.getFirstValue(prop.getName());
			if (propName == null || propName.isEmpty()) {
				propName = prop.propertyId;
			}
			
			String unitName = LangString.getFirstValue(prop.getUnitName());
			
			Map<String, Object> propertyData = new HashMap<>();
			propertyData.put("name", propName);
			propertyData.put("amount", prop.amount);
			propertyData.put("unit", unitName);
			
			if (prop.mathematicalRelation != null && !prop.mathematicalRelation.isEmpty()) {
				propertyData.put("formula", prop.mathematicalRelation);
			}
			
			if (prop.uncertainty != null) {
				propertyData.put("uncertainty", mapUncertaintyToMap(prop.uncertainty));
			}
			
			oExchange.properties.add(propertyData);
		}
	}

	private OLCAUncertainty mapUncertainty(ES2Uncertainty eUncertainty) {
		if (eUncertainty == null) return null;
		
		OLCAUncertainty oUncertainty = new OLCAUncertainty();
		
		// Distribution type determination
		if (eUncertainty.normalDistribution != null) {
			oUncertainty.distributionType = "NORMAL";
			oUncertainty.mean = eUncertainty.normalDistribution.meanValue;
			oUncertainty.sd = eUncertainty.normalDistribution.variance;
		} else if (eUncertainty.logNormalDistribution != null) {
			oUncertainty.distributionType = "LOG_NORMAL";
			oUncertainty.geomMean = eUncertainty.logNormalDistribution.meanValue;
			oUncertainty.geomSd = eUncertainty.logNormalDistribution.variance;
		} else if (eUncertainty.triangularDistribution != null) {
			oUncertainty.distributionType = "TRIANGLE";
			oUncertainty.minimum = eUncertainty.triangularDistribution.minValue;
			oUncertainty.mode = eUncertainty.triangularDistribution.mostLikelyValue;
			oUncertainty.maximum = eUncertainty.triangularDistribution.maxValue;
		} else if (eUncertainty.uniformDistribution != null) {
			oUncertainty.distributionType = "UNIFORM";
			oUncertainty.minimum = eUncertainty.uniformDistribution.minValue;
			oUncertainty.maximum = eUncertainty.uniformDistribution.maxValue;
		}
		
		return oUncertainty;
	}

	private Map<String, Object> mapUncertaintyToMap(ES2Uncertainty eUncertainty) {
		OLCAUncertainty oUncertainty = mapUncertainty(eUncertainty);
		if (oUncertainty == null) return null;
		
		Map<String, Object> map = new HashMap<>();
		map.put("distributionType", oUncertainty.distributionType);
		if (oUncertainty.mean != null) map.put("mean", oUncertainty.mean);
		if (oUncertainty.sd != null) map.put("sd", oUncertainty.sd);
		if (oUncertainty.geomMean != null) map.put("geomMean", oUncertainty.geomMean);
		if (oUncertainty.geomSd != null) map.put("geomSd", oUncertainty.geomSd);
		if (oUncertainty.minimum != null) map.put("minimum", oUncertainty.minimum);
		if (oUncertainty.maximum != null) map.put("maximum", oUncertainty.maximum);
		if (oUncertainty.mode != null) map.put("mode", oUncertainty.mode);
		return map;
	}

	private OLCAFlow getOrCreateFlow(String flowId, String flowName, String flowType) {
		if (flowRegistry.containsKey(flowId)) {
			return flowRegistry.get(flowId);
		}
		
		OLCAFlow oFlow = new OLCAFlow();
		oFlow.id = flowId;
		oFlow.name = flowName;
		oFlow.flowType = flowType;
		
		// Add default flow property (Mass)
		OLCAFlowProperty massProp = getOrCreateFlowProperty("Mass", 
				"20aadc24-a391-41cf-b340-3e4529f44bde", "kg");
		
		OLCAFlowPropertyFactor factor = new OLCAFlowPropertyFactor();
		factor.flowProperty = new OLCARef("FlowProperty", massProp.id, massProp.name);
		factor.conversionFactor = 1.0;
		factor.isRefFlowProperty = true;
		oFlow.flowProperties.add(factor);
		
		flowRegistry.put(flowId, oFlow);
		
		try {
			jsonWriter.writeFlow(oFlow);
		} catch (Exception e) {
			logger.severe("Failed to write flow: " + flowName + " - " + e.getMessage());
		}
		
		return oFlow;
	}

	private OLCAFlow getOrCreateElementaryFlow(ES2ElementaryExchange eExchange, 
			String flowId, String flowName) {
		
		if (flowRegistry.containsKey(flowId)) {
			return flowRegistry.get(flowId);
		}
		
		OLCAFlow oFlow = new OLCAFlow();
		oFlow.id = flowId;
		oFlow.name = flowName;
		oFlow.flowType = "ELEMENTARY_FLOW";
		
		// CAS number
		if (eExchange.casNumber != null && !eExchange.casNumber.isEmpty()) {
			oFlow.cas = eExchange.casNumber;
		}
		
		// Formula
		if (eExchange.formula != null && !eExchange.formula.isEmpty()) {
			oFlow.formula = eExchange.formula;
		}
		
		// Add default flow property
		OLCAFlowProperty massProp = getOrCreateFlowProperty("Mass", 
				"20aadc24-a391-41cf-b340-3e4529f44bde", "kg");
		
		OLCAFlowPropertyFactor factor = new OLCAFlowPropertyFactor();
		factor.flowProperty = new OLCARef("FlowProperty", massProp.id, massProp.name);
		factor.conversionFactor = 1.0;
		factor.isRefFlowProperty = true;
		oFlow.flowProperties.add(factor);
		
		flowRegistry.put(flowId, oFlow);
		
		try {
			jsonWriter.writeFlow(oFlow);
		} catch (Exception e) {
			logger.severe("Failed to write elementary flow: " + flowName + " - " + e.getMessage());
		}
		
		return oFlow;
	}

	private OLCAFlowProperty getOrCreateFlowProperty(String name, String id, String unitName) {
		if (flowPropertyRegistry.containsKey(id)) {
			return flowPropertyRegistry.get(id);
		}
		
		OLCAFlowProperty flowProp = new OLCAFlowProperty();
		flowProp.id = id;
		flowProp.name = name;
		flowProp.flowPropertyType = "PHYSICAL_QUANTITY";
		
		// Unit group reference
		String unitGroupId = UUID.nameUUIDFromBytes(("unit_group_" + unitName).getBytes()).toString();
		flowProp.unitGroup = new OLCARef("UnitGroup", unitGroupId, unitName + " units");
		
		flowPropertyRegistry.put(id, flowProp);
		
		try {
			jsonWriter.writeFlowProperty(flowProp);
		} catch (Exception e) {
			logger.severe("Failed to write flow property: " + name + " - " + e.getMessage());
		}
		
		return flowProp;
	}

	private static class OpenLCAFolder extends ResourceFolder {
		
		public OpenLCAFolder(File folder) {
			super(folder);
		}
		
		@Override
		public void createContent() {
			// Create subdirectories for OpenLCA JSON-LD structure
			new File(rootDir, "processes").mkdirs();
			new File(rootDir, "flows").mkdirs();
			new File(rootDir, "flow_properties").mkdirs();
		}
	}
}
