package org.openlca.olcatdb.openlca;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * An exchange in an OpenLCA process (input or output).
 * Preserves all ES2 properties including allocation factors, formulas, etc.
 */
public class OLCAExchange {
	
	public Integer internalId;
	public Boolean isInput;
	public Boolean isQuantitativeReference;
	public Boolean isAvoidedProduct;
	
	public OLCARef flow;
	public OLCARef flowProperty;
	public OLCARef unit;
	public OLCARef location;
	public OLCARef defaultProvider;
	
	public Double amount;
	public String amountFormula; // Formula for calculated amounts
	public String description;
	
	public Double costValue;
	public String costFormula;
	public OLCARef currency;
	
	public OLCAUncertainty uncertainty;
	public String dqEntry; // Data quality entry
	
	// ES2-specific properties preserved as custom fields (List to preserve duplicates)
	public List<Map<String, Object>> properties; // Custom properties from ES2
	public List<Map<String, Object>> transferCoefficients; // Transfer coefficients
	
	public OLCAExchange() {
		this.properties = new ArrayList<>();
		this.transferCoefficients = new ArrayList<>();
	}
	
	/**
	 * Add a custom property from EcoSpold2 (e.g., carbon content, heating value).
	 * Properties can have duplicate IDs with different values (e.g., for allocation).
	 */
	public void addProperty(String name, Double amount, String unit) {
		Map<String, Object> prop = new HashMap<>();
		prop.put("name", name);
		prop.put("amount", amount);
		prop.put("unit", unit);
		properties.add(prop);
	}
}
