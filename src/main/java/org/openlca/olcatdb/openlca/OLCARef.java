package org.openlca.olcatdb.openlca;

/**
 * A reference to another entity in the OpenLCA schema.
 * Contains minimal information to identify the referenced entity.
 */
public class OLCARef {
	
	public String type; // @type field (e.g., "Flow", "Process", "FlowProperty")
	public String id;   // @id field (UUID)
	public String name;
	public String category;
	
	public OLCARef() {
	}
	
	public OLCARef(String type, String id, String name) {
		this.type = type;
		this.id = id;
		this.name = name;
	}
}
