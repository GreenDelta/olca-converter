package org.openlca.olcatdb.openlca;

/**
 * Conversion factor for a flow property in a flow.
 */
public class OLCAFlowPropertyFactor {
	
	public OLCARef flowProperty;
	public Double conversionFactor;
	public Boolean isRefFlowProperty; // true for reference flow property (factor must be 1.0)
	
	public OLCAFlowPropertyFactor() {
	}
	
	public OLCAFlowPropertyFactor(OLCARef flowProperty, Double conversionFactor, Boolean isRef) {
		this.flowProperty = flowProperty;
		this.conversionFactor = conversionFactor;
		this.isRefFlowProperty = isRef;
	}
}
