package org.openlca.olcatdb.openlca;

/**
 * A parameter in an OpenLCA process that can have formulas.
 * Fully preserves EcoSpold2 mathematical relations.
 */
public class OLCAParameter {
	
	public String name;
	public String description;
	public Double value;
	public String formula; // Mathematical relation from ES2
	public Boolean isInputParameter;
	public String scope; // "PROCESS", "GLOBAL", "IMPACT_METHOD"
	public OLCAUncertainty uncertainty;
	
	public OLCAParameter() {
	}
	
	public OLCAParameter(String name, Double value) {
		this.name = name;
		this.value = value;
		this.scope = "PROCESS";
	}
	
	public OLCAParameter(String name, String formula) {
		this.name = name;
		this.formula = formula;
		this.scope = "PROCESS";
	}
}
