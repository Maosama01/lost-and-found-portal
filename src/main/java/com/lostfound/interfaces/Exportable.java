package com.lostfound.interfaces;

import java.io.IOException;

/**
 * Interface for entities that can export their data to external file formats.
 */
public interface Exportable {

    /**
     * Exports data to a CSV file using FileWriter and BufferedWriter.
     * @param filePath absolute path for the output file
     * @throws IOException if the file cannot be written
     */
    void exportToCSV(String filePath) throws IOException;

    /**
     * Exports data to a PDF-style text report using FileOutputStream and PrintStream.
     * @param filePath absolute path for the output file
     * @throws IOException if the file cannot be written
     */
    void exportToPDF(String filePath) throws IOException;
}
