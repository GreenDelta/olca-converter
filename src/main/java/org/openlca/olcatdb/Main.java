package org.openlca.olcatdb;

import java.io.File;

import javax.swing.UIManager;
import javax.swing.UIManager.LookAndFeelInfo;

import org.openlca.olcatdb.conversion.Conversion;
import org.openlca.olcatdb.conversion.ConversionDispatch;
import org.openlca.olcatdb.conversion.Monitor;
import org.openlca.olcatdb.conversion.Task;
import org.openlca.olcatdb.conversion.XMLProcessFormat;
import org.openlca.olcatdb.swing.ConversionWindow;

/**
 * The entry point of the application.
 * 
 * @author Michael Srocka
 * @author Imo Graf
 * 
 */
public class Main {

	/**
	 * Run a conversion or open the application window.
	 */
	public static void main(String[] args) {
		if (args == null || args.length == 0) {

			// set the look and feel
			// if the Nimbus look and feel is available it is selected
			// otherwise the platforms look and feel is selected
			try {
				String lookAndFeel = null;
				for (LookAndFeelInfo info : UIManager
						.getInstalledLookAndFeels()) {
					if ("Nimbus".equals(info.getName())) {
						UIManager.setLookAndFeel(info.getClassName());
						lookAndFeel = info.getClassName();
						break;
					}
				}
				if (lookAndFeel == null) {
					lookAndFeel = UIManager.getSystemLookAndFeelClassName();
				}
				UIManager.setLookAndFeel(lookAndFeel);
			} catch (Exception e) {
				e.printStackTrace();
			}

			java.awt.EventQueue.invokeLater(new Runnable() {
				public void run() {
					ConversionWindow.getInstance().setVisible(true);
				}
			});

		} else {
			// interpret the command line arguments
			if (args[0] != null
					&& (args[0].equals("-h") || args[0].equals("-help"))) {
				printHelp();
			} else if (args[0] != null && args[0].equals("-c")) {
				runConversion(args);
			} else {
				System.out.println("Unknown argument: " + args[0]);
				printHelp();
			}
		}

	}

	private static void runConversion(String[] args) {
		File source = null;
		File target = null;
		XMLProcessFormat format = null;
		boolean splitCSV = false;
		String lang = "en";
		File masterData = null;

		for (int i = 1; i < args.length; i++) {
			String arg = args[i];
			if ("-from".equals(arg) && i + 1 < args.length) {
				source = new File(args[++i]);
			} else if ("-to".equals(arg) && i + 1 < args.length) {
				target = new File(args[++i]);
			} else if ("-format".equals(arg) && i + 1 < args.length) {
				String f = args[++i];
				if ("EcoSpold1".equalsIgnoreCase(f))
					format = XMLProcessFormat.EcoSpold1;
				else if ("EcoSpold2".equalsIgnoreCase(f))
					format = XMLProcessFormat.EcoSpold2;
				else if ("ILCD".equalsIgnoreCase(f))
					format = XMLProcessFormat.ILCD;
				else if ("ILCD_ZIP".equalsIgnoreCase(f)
						|| "ILCD (ZIP for openLCA)".equalsIgnoreCase(f))
					format = XMLProcessFormat.ILCD_ZIP;
				else if ("OpenLCA".equalsIgnoreCase(f) || "OpenLCA_JSON".equalsIgnoreCase(f)
						|| "OpenLCA JSON-LD".equalsIgnoreCase(f))
					format = XMLProcessFormat.OpenLCA_JSON;
				else if ("CSV".equalsIgnoreCase(f))
					format = XMLProcessFormat.CSV;
			} else if ("-master".equals(arg) && i + 1 < args.length) {
				masterData = new File(args[++i]);
			}
		}

		if (source == null || target == null || format == null) {
			System.out.println("Missing required arguments.");
			printHelp();
			return;
		}

		try {
			Conversion conversion = ConversionDispatch.createConversion(source,
					target, format, splitCSV, lang, masterData);
			conversion.setMonitor(new ConsoleMonitor());
			conversion.run();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private static class ConsoleMonitor implements Monitor {
		@Override
		public void begin(int size) {
			System.out.println("Conversion started. Total steps: " + size);
		}

		@Override
		public void progress(String step, int worked) {
			System.out.println("Progress: " + step);
		}

		@Override
		public void finished(Task task) {
			System.out.println("Conversion finished.");
		}
	}

	/**
	 * Prints the allowed arguments for the command line control.
	 */
	private static void printHelp() {
		System.out.println("Converter options:");
		System.out.println("-h | -help : prints this message");
		System.out.println("-c -from <path> -to <path> -format <format> "
				+ ": converts an XML or ZIP file from the given "
				+ "path to the give directory using one of the "
				+ "allowed formats: EcoSpold1, EcoSpold2, ILCD, ILCD_ZIP, OpenLCA");
		System.out.println("Note: Use the GUI for most conversions (run without arguments)");
	}

}
