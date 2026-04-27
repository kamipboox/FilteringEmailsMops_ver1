package com.kamil.filteringemails;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.FlagTerm;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class EmailProcessor  {
    // clone repo to github & and create .jar from maven
    //   // Change pom.xml from gpt ? or from ver 0 - DONE
    //    // add unity test? JUnit ?
    // later create docker with java container and set env vairiables out there on hp

    //do i have config.properties in module's repo ?
    // CONFIG (host stays hardcoded)
    //private static final String HOST = "imap.wp.pl";
    private static final Properties FOLDERS= new Properties();
    // ENV VARIABLES
    //static File file=new File("/Users/kamilpiasecki/IdeaProjects/Map_Project/config.properties");
    private static String EMAIL;   //System.getenv("MAIL_EMAIL");
    private  static String PASSWORD; // = System.getenv("MAIL_PASSWORD");

    static {
        try {
            FileReader reader=new FileReader("/Users/kamilpiasecki/Downloads/config.properties");
            FOLDERS.load(reader);
            //EMAIL = new FileReader("config.properties").toString();        //FileInputStream("config.properties").toString();
            //PASSWORD = new FileReader("config.properties").toString();
        } catch ( IOException e1) {
            throw new RuntimeException(e1);
        }
    }



    // RULES

        //NOW IS TEST EMAILS RECIEVING - ONLY ONE EMAILBOX -kamipiatest@wp.pl -SO ONLY I CAN IT MOVE TO ONE BOX LIKE TO "Kadry"
    //private static final  Map<String, String> FOLDERS1 = new HashMap<>();
        // I NEED DO FOWARDING ON EACH MAILBOX WITH PRESERVING TO HEADERS INFO, WHILE FOWARDING- GPT LIKE THIS:
        // msg.getAllRecipients();
    //msg.getHeader("Delivered-To");
    //msg.getHeader("X-Original-To");
    static {
        FOLDERS.put("dyrektor@mops.pl", "Dyrektor");
        FOLDERS.put("sekretariat@mops.pl", "Sekretariat");
        FOLDERS.put("kadry@mops.pl", "Kadry");
        FOLDERS.put("kamipiatest@wp.pl", "Dyrektor");

    }

    public static void main(String[] args) throws Exception {

       EMAIL= FOLDERS.getProperty("EMAIL");
        PASSWORD= FOLDERS.getProperty("PASSWORD");

        if (EMAIL == null || PASSWORD == null) {
            throw new RuntimeException("Set EMAIL and PASSWORD IN config.properties file");          //"Set MAIL_EMAIL and MAIL_PASSWORD environment variables");
        }

        while (true) {
            processEmails();
            Thread.sleep(30000);
        }
    }

    private static void processEmails() throws Exception {
        // Get jakarta documentation
        //Properties props = new Properties();
        FOLDERS.put("mail.store.protocol", "imap");
        FOLDERS.put("mail.imap.host", "imap.wp.pl");
        FOLDERS.put("mail.imap.port", "993");
        FOLDERS.put("mail.imap.ssl.enable", "true");

        Session session = Session.getInstance(FOLDERS);
        Store store = session.getStore("imap");
        store.connect(FOLDERS.getProperty("mail.imap.host"), EMAIL, PASSWORD);

        Folder inbox=store.getFolder("INBOX");
        inbox.open(Folder.READ_WRITE);
        System.out.println("folder "+inbox.getMessage(1).getSubject());

        Message[] messages = inbox.search(
                new FlagTerm(new Flags(Flags.Flag.SEEN), false)
        );

        for (Message msg : messages) {

            Address[] toAddresses = msg.getRecipients(Message.RecipientType.TO);
            if (toAddresses == null) continue;

            for (Address addr : toAddresses) {

                if (addr instanceof InternetAddress) {
                    String emailTo = ((InternetAddress) addr).getAddress();

                    for (String key : FOLDERS.stringPropertyNames()) {   // was String key

                        if (emailTo.contains(key)) {
                            moveMessage(store, inbox, msg, (String) FOLDERS.get(key));
                        }
                    }
                }
            }
        }

        inbox.close(true);
        store.close();
    }

    private static void moveMessage(Store store, Folder source, Message msg, String targetName) throws Exception {

        Folder target = store.getFolder(targetName);

        if (!target.exists()) {
            target.create(Folder.HOLDS_MESSAGES);
        }

        target.open(Folder.READ_WRITE);

        source.copyMessages(new Message[]{msg}, target);
        msg.setFlag(Flags.Flag.DELETED, true);

        target.close(false);
    }
}