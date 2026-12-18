package com.profiler.mobilemoneyprofiler;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MobileMoneyProfiler {
    int databasePort;
    String databaseName;
    String databaseUser;
    String databasePassword;
    String databaseServerName;


    public static void main(String[] args) throws InterruptedException {
        // Create an instance of MobileMoneyProfiler to call the loadConfigs method
        MobileMoneyProfiler profiler = new MobileMoneyProfiler();
        try {
            profiler.loadConfigs(); 
            while (true) crunchFiles();
        } catch (IOException ex) {
            Logger.getLogger(MobileMoneyProfiler.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    // Load configuration properties from a file
    public void loadConfigs() throws IOException {
        Properties props = new Properties();
        
        // Load the properties file from the resources folder
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                System.out.println("Sorry, unable to find config.properties");
                return;
            }

            // Load properties from the input stream
            props.load(input);

            // Retrieve properties
            databasePort = Integer.parseInt(props.getProperty("databasePort"));
            databaseName = props.getProperty("databaseName");
            databaseUser  = props.getProperty("databaseUser "); // Removed extra space
            databasePassword = props.getProperty("databasePassword");
            databaseServerName = props.getProperty("databaseServerName");

        } catch (IOException e) {
            System.err.println("Error loading properties file: " + e.getMessage());
            throw e; // Rethrow the exception to be handled in main
        }
    }
    
    
    public static void crunchFiles() throws InterruptedException{
        PdfReader reader = null;
        UserStatement stmt = getNextFile();
        
        if(stmt != null){
            String new_file_path = getParam("NEW_PDF_FILE_PATH") + stmt.getFileName();
            String chew_file_path = getParam("CHEW_PDF_FILE_PATH") + stmt.getFileName();
            String arch_file_path = getParam("ARCH_PDF_FILE_PATH") + stmt.getFileName();
            String complete_sms = getParam("COMPLETE_CRUNCH_SMS");
            String pwd  = stmt.getDecryptionKey();

            File file = new File(chew_file_path);
            file.getParentFile().mkdirs();

            try{
                try{
                    reader = new PdfReader(new_file_path, pwd.getBytes());
                }catch(IOException  e){
                    logger.error("-- Error Decrypting file ... Wrong Decryption Key" + e.getStackTrace());
                    setFileStatus(stmt.getId(),3);
                    return;
                }
                PdfStamper stamper = new PdfStamper(reader, new FileOutputStream(chew_file_path));
                stamper.close();
                reader.close();
                
                System.out.println("================================================================================");
                System.out.println("Chewing "+stmt.getFileName());
                System.out.println("================================================================================");
                
                setFileStatus(stmt.getId(),1);
                scanPdfData(chew_file_path);

                Path fileToDeletePath = Paths.get(chew_file_path);
                Files.delete(fileToDeletePath);

                //archiveFile(arch_file_path);

                sendSMS(stmt.getPhoneNumber(), complete_sms);

                setFileStatus(stmt.getId(),2);
           
            }catch(DocumentException | IOException e){
                logger.error(e.getStackTrace());
                setFileStatus(stmt.getId(),4);
            } 
        }else{
            System.out.println("================================= There are no files at the moment ==================================");  
        }
        
        dataLineSet = false;
        Thread.sleep(5000);
    }     
    
}
