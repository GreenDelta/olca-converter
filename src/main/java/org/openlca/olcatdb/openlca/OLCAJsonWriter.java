package org.openlca.olcatdb.openlca;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * JSON-LD serializer for OpenLCA data sets.
 * Writes OpenLCA entities to JSON files following the OpenLCA schema.
 */
public class OLCAJsonWriter {
	
	private Gson gson;
	private File outputDir;
	
	public OLCAJsonWriter(File outputDir) {
		this.outputDir = outputDir;
		this.gson = new GsonBuilder()
				.setPrettyPrinting()
				.serializeNulls() // Keep nulls for optional fields
				.create();
	}
	
	/**
	 * Write a process to JSON file.
	 */
	public void writeProcess(OLCAProcess process) throws IOException {
		File processDir = new File(outputDir, "processes");
		processDir.mkdirs();
		
		File jsonFile = new File(processDir, process.id + ".json");
		try (FileWriter writer = new FileWriter(jsonFile)) {
			// Manually construct JSON-LD with @type and @id
			writer.write("{\n");
			writer.write("  \"@type\": \"Process\",\n");
			writer.write("  \"@id\": \"" + escape(process.id) + "\",\n");
			writer.write("  \"name\": \"" + escape(process.name) + "\",\n");
			
			if (process.description != null) {
				writer.write("  \"description\": \"" + escape(process.description) + "\",\n");
			}
			if (process.category != null) {
				writer.write("  \"category\": \"" + escape(process.category) + "\",\n");
			}
			if (process.version != null) {
				writer.write("  \"version\": \"" + escape(process.version) + "\",\n");
			}
			if (process.lastChange != null) {
				writer.write("  \"lastChange\": \"" + escape(process.lastChange) + "\",\n");
			}
			if (process.processType != null) {
				writer.write("  \"processType\": \"" + process.processType + "\",\n");
			}
			if (process.location != null) {
				writer.write("  \"location\": " + refToJson(process.location) + ",\n");
			}
			if (process.isInfrastructureProcess != null) {
				writer.write("  \"isInfrastructureProcess\": " + process.isInfrastructureProcess + ",\n");
			}
			if (process.lastInternalId != null) {
				writer.write("  \"lastInternalId\": " + process.lastInternalId + ",\n");
			}
			
			// Parameters
			if (process.parameters != null && !process.parameters.isEmpty()) {
				writer.write("  \"parameters\": [\n");
				for (int i = 0; i < process.parameters.size(); i++) {
					OLCAParameter param = process.parameters.get(i);
					writer.write("    {\n");
					writer.write("      \"name\": \"" + escape(param.name) + "\",\n");
					if (param.description != null) {
						writer.write("      \"description\": \"" + escape(param.description) + "\",\n");
					}
					if (param.value != null) {
						writer.write("      \"value\": " + param.value + ",\n");
					}
					if (param.formula != null) {
						writer.write("      \"formula\": \"" + escape(param.formula) + "\",\n");
					}
					if (param.isInputParameter != null) {
						writer.write("      \"isInputParameter\": " + param.isInputParameter + ",\n");
					}
					if (param.scope != null) {
						writer.write("      \"scope\": \"" + param.scope + "\"\n");
					}
					writer.write("    }" + (i < process.parameters.size() - 1 ? "," : "") + "\n");
				}
				writer.write("  ],\n");
			}
			
			// Exchanges
			if (process.exchanges != null && !process.exchanges.isEmpty()) {
				writer.write("  \"exchanges\": [\n");
				for (int i = 0; i < process.exchanges.size(); i++) {
					OLCAExchange exchange = process.exchanges.get(i);
					writer.write("    {\n");
					writer.write("      \"@type\": \"Exchange\",\n");
					if (exchange.internalId != null) {
						writer.write("      \"internalId\": " + exchange.internalId + ",\n");
					}
					if (exchange.isInput != null) {
						writer.write("      \"isInput\": " + exchange.isInput + ",\n");
					}
					if (exchange.isQuantitativeReference != null) {
						writer.write("      \"isQuantitativeReference\": " + exchange.isQuantitativeReference + ",\n");
					}
					if (exchange.flow != null) {
						writer.write("      \"flow\": " + refToJson(exchange.flow) + ",\n");
					}
					if (exchange.flowProperty != null) {
						writer.write("      \"flowProperty\": " + refToJson(exchange.flowProperty) + ",\n");
					}
					if (exchange.unit != null) {
						writer.write("      \"unit\": " + refToJson(exchange.unit) + ",\n");
					}
					if (exchange.amount != null) {
						writer.write("      \"amount\": " + exchange.amount + ",\n");
					}
					if (exchange.amountFormula != null) {
						writer.write("      \"amountFormula\": \"" + escape(exchange.amountFormula) + "\",\n");
					}
					if (exchange.description != null) {
						writer.write("      \"description\": \"" + escape(exchange.description) + "\",\n");
					}
					
					// Custom ES2 properties
					if (!exchange.properties.isEmpty()) {
						writer.write("      \"es2Properties\": " + gson.toJson(exchange.properties) + ",\n");
					}
					if (!exchange.transferCoefficients.isEmpty()) {
						writer.write("      \"es2TransferCoefficients\": " + gson.toJson(exchange.transferCoefficients) + ",\n");
					}
					
					// Remove trailing comma from last field
					String lastLine = "      \"_marker\": true\n";
					writer.write(lastLine);
					writer.write("    }" + (i < process.exchanges.size() - 1 ? "," : "") + "\n");
				}
				writer.write("  ]\n");
			}
			
			writer.write("}\n");
		}
	}
	
	/**
	 * Write a flow to JSON file.
	 */
	public void writeFlow(OLCAFlow flow) throws IOException {
		File flowDir = new File(outputDir, "flows");
		flowDir.mkdirs();
		
		File jsonFile = new File(flowDir, flow.id + ".json");
		try (FileWriter writer = new FileWriter(jsonFile)) {
			writer.write(gson.toJson(flow));
		}
	}
	
	/**
	 * Write a flow property to JSON file.
	 */
	public void writeFlowProperty(OLCAFlowProperty flowProperty) throws IOException {
		File flowPropDir = new File(outputDir, "flow_properties");
		flowPropDir.mkdirs();
		
		File jsonFile = new File(flowPropDir, flowProperty.id + ".json");
		try (FileWriter writer = new FileWriter(jsonFile)) {
			writer.write(gson.toJson(flowProperty));
		}
	}
	
	/**
	 * Write olca-schema.json metadata file.
	 */
	public void writeMetadata() throws IOException {
		File metadataFile = new File(outputDir, "olca-schema.json");
		try (FileWriter writer = new FileWriter(metadataFile)) {
			writer.write("{\n");
			writer.write("  \"@type\": \"package\",\n");
			writer.write("  \"formatVersion\": \"2\",\n");
			writer.write("  \"createdAt\": \"" + new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").format(new Date()) + "\",\n");
			writer.write("  \"createdBy\": \"olca-converter\"\n");
			writer.write("}\n");
		}
	}
	
	private String refToJson(OLCARef ref) {
		if (ref == null) return "null";
		StringBuilder sb = new StringBuilder();
		sb.append("{");
		sb.append("\"@type\":\"").append(ref.type).append("\"");
		if (ref.id != null) {
			sb.append(",\"@id\":\"").append(ref.id).append("\"");
		}
		if (ref.name != null) {
			sb.append(",\"name\":\"").append(escape(ref.name)).append("\"");
		}
		if (ref.category != null) {
			sb.append(",\"category\":\"").append(escape(ref.category)).append("\"");
		}
		sb.append("}");
		return sb.toString();
	}
	
	private String escape(String str) {
		if (str == null) return "";
		return str.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\n", "\\n")
				.replace("\r", "\\r")
				.replace("\t", "\\t");
	}
}
