package org.openlca.olcatdb.openlca;

/**
 * Uncertainty distribution for OpenLCA parameters and exchanges.
 */
public class OLCAUncertainty {
	
	public String distributionType; // "NORMAL", "LOG_NORMAL", "UNIFORM", "TRIANGLE"
	public Double mean;
	public Double meanFormula;
	public Double geomMean;
	public Double geomSd;
	public Double minimum;
	public Double maximum;
	public Double mode;
	public Double sd;
	
	public OLCAUncertainty() {
	}
}
