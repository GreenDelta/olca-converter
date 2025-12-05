package org.openlca.olcatdb.openlca;

/**
 * A flow property (quantity) in OpenLCA (e.g., Mass, Energy, Volume).
 */
public class OLCAFlowProperty {
	
	public String type = "FlowProperty"; // @type field
	public String id;  // @id field (UUID)
	public String name;
	public String description;
	public String category;
	public String version;
	public String lastChange;
	
	public String flowPropertyType; // "PHYSICAL_QUANTITY" or "ECONOMIC_QUANTITY"
	public OLCARef unitGroup;
	
	public OLCAFlowProperty() {
	}
	
	public OLCAFlowProperty(String id, String name) {
		this.id = id;
		this.name = name;
		this.flowPropertyType = "PHYSICAL_QUANTITY";
	}
}
