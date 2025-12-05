package org.openlca.olcatdb.openlca;

import java.util.ArrayList;
import java.util.List;

/**
 * An OpenLCA process with full support for parameters, formulas, and exchange properties.
 * This format preserves all data from EcoSpold2 without loss.
 */
public class OLCAProcess {
	
	public String type = "Process"; // @type field
	public String id;  // @id field (UUID)
	public String name;
	public String description;
	public String category;
	public String version;
	public String lastChange;
	
	public String processType; // "UNIT_PROCESS" or "LCI_RESULT"
	public OLCARef location;
	public Boolean isInfrastructureProcess;
	
	public List<OLCAExchange> exchanges;
	public List<OLCAParameter> parameters;
	public OLCAProcessDocumentation processDocumentation;
	
	public String defaultAllocationMethod; // "PHYSICAL", "ECONOMIC", "CAUSAL", "NONE"
	public Integer lastInternalId;
	
	public List<String> tags;
	
	public OLCAProcess() {
		this.exchanges = new ArrayList<>();
		this.parameters = new ArrayList<>();
		this.tags = new ArrayList<>();
	}
}
