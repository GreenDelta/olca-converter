package org.openlca.olcatdb.openlca;

import java.util.ArrayList;
import java.util.List;

/**
 * An OpenLCA flow (product, waste, or elementary flow).
 */
public class OLCAFlow {
	
	public String type = "Flow"; // @type field
	public String id;  // @id field (UUID)
	public String name;
	public String description;
	public String category;
	public String version;
	public String lastChange;
	
	public String flowType; // "ELEMENTARY_FLOW", "PRODUCT_FLOW", "WASTE_FLOW"
	public String cas; // CAS number
	public String formula; // Chemical formula
	public String synonyms;
	public Boolean isInfrastructureFlow;
	
	public OLCARef location;
	public List<OLCAFlowPropertyFactor> flowProperties;
	public List<String> tags;
	
	public OLCAFlow() {
		this.flowProperties = new ArrayList<>();
		this.tags = new ArrayList<>();
	}
}
