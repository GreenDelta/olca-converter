package org.openlca.olcatdb.openlca;

import java.util.ArrayList;
import java.util.List;

/**
 * Documentation metadata for an OpenLCA process.
 */
public class OLCAProcessDocumentation {
	
	public String creationDate;
	public Boolean isCopyrightProtected;
	public String timeDescription;
	public String technologyDescription;
	public String dataCollectionDescription;
	public String completenessDescription;
	public String dataSelectionDescription;
	public String reviewDetails;
	public String dataTreatmentDescription;
	public String inventoryMethodDescription;
	public String modelingConstantsDescription;
	public String samplingDescription;
	public String restrictionsDescription;
	public String intendedApplication;
	public String projectDescription;
	public String geographyDescription;
	
	public OLCARef publication;
	public OLCARef dataDocumentor;
	public OLCARef dataGenerator;
	public OLCARef dataSetOwner;
	public OLCARef reviewer;
	
	public List<OLCARef> sources;
	
	public OLCAProcessDocumentation() {
		this.sources = new ArrayList<>();
	}
}
