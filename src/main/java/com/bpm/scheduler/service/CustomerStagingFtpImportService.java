package com.bpm.scheduler.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.apache.commons.net.ftp.FTPReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CustomerStagingFtpImportService {

    private static final Logger log = LoggerFactory.getLogger(CustomerStagingFtpImportService.class);

    private final CustomerStagingBulkInsertWriter bulkInsertWriter;
    private final String host;
    private final int port;
    private final String ftpUsername;
    private final String ftpPassword;
    private final boolean hasHeader;
    private final String delimiterRegex;
    private final DateTimeFormatter birthdayFormatter;
    private final int chunkSize;
    private final int downloadThreads;
    private final String archiveDir;

    public CustomerStagingFtpImportService(
        CustomerStagingBulkInsertWriter bulkInsertWriter,
        @Value("${app.customer-staging-ftp.host}") String host,
        @Value("${app.customer-staging-ftp.port:21}") int port,
        @Value("${app.customer-staging-ftp.username}") String ftpUsername,
        @Value("${app.customer-staging-ftp.password}") String ftpPassword,
        @Value("${app.customer-staging-ftp.has-header:true}") boolean hasHeader,
        @Value("${app.customer-staging-ftp.delimiter:\\t}") String delimiter,
        @Value("${app.customer-staging-ftp.birthday-format:yyyy-MM-dd}") String birthdayFormat,
        @Value("${app.customer-staging-ftp.chunk-size:1000}") int chunkSize,
        @Value("${app.customer-staging-ftp.download-threads:4}") int downloadThreads,
        @Value("${app.customer-staging-ftp.archive-dir:archive}") String archiveDir
    ) {
        this.bulkInsertWriter = bulkInsertWriter;
        this.host = host;
        this.port = port;
        this.ftpUsername = ftpUsername;
        this.ftpPassword = ftpPassword;
        this.hasHeader = hasHeader;
        this.delimiterRegex = Pattern.quote(resolveDelimiter(delimiter));
        this.birthdayFormatter = DateTimeFormatter.ofPattern(birthdayFormat);
        this.chunkSize = chunkSize;
        this.downloadThreads = downloadThreads;
        this.archiveDir = archiveDir;
    }

    public void importFromFtp() throws Exception {
        List<String> fileNames = listFtpFiles();
        if (fileNames.isEmpty()) {
            return;
        }

        int threads = Math.min(downloadThreads, fileNames.size());
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<CompletableFuture<Void>> futures = fileNames.stream()
                .map(fileName -> CompletableFuture.runAsync(
                    () -> downloadAndProcessFile(fileName), executor))
                .toList();
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } finally {
            executor.shutdownNow();
        }
    }

    private List<String> listFtpFiles() throws IOException {
        FTPClient ftpClient = new FTPClient();
        try {
            connectAndLogin(ftpClient);
            FTPFile[] files = ftpClient.listFiles();
            List<String> names = new ArrayList<>();
            for (FTPFile file : files) {
                if (file.isFile()) {
                    names.add(file.getName());
                }
            }
            return names;
        } finally {
            disconnectQuietly(ftpClient);
        }
    }

    private void downloadAndProcessFile(String fileName) {
        FTPClient ftpClient = new FTPClient();
        try {
            connectAndLogin(ftpClient);
            InputStream stream = ftpClient.retrieveFileStream(fileName);
            if (stream == null) {
                return;
            }
            parseCsvInChunks(stream, this::processChunk);
            if (!ftpClient.completePendingCommand()) {
                throw new IllegalStateException(
                    "FTP transfer did not complete successfully for file: " + fileName);
            }
            archiveFile(ftpClient, fileName);
        } catch (IOException e) {
            throw new RuntimeException("Failed to process FTP file: " + fileName, e);
        } finally {
            disconnectQuietly(ftpClient);
        }
    }

    private void archiveFile(FTPClient ftpClient, String fileName) throws IOException {
        ftpClient.makeDirectory(archiveDir);
        String destination = archiveDir + "/" + fileName;
        if (!ftpClient.rename(fileName, destination)) {
            log.warn("Could not move FTP file '{}' to archive '{}' — it may be re-processed on the next run", fileName, destination);
        } else {
            log.info("Archived FTP file '{}' to '{}'", fileName, destination);
        }
    }

    private void parseCsvInChunks(InputStream stream, Consumer<List<ParsedCustomerRow>> chunkConsumer)
        throws IOException {
        List<ParsedCustomerRow> buffer = new ArrayList<>(chunkSize);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            boolean skipHeader = hasHeader;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (skipHeader) {
                    skipHeader = false;
                    continue;
                }
                ParsedCustomerRow row = parseLine(line);
                if (row != null) {
                    buffer.add(row);
                    if (buffer.size() >= chunkSize) {
                        chunkConsumer.accept(new ArrayList<>(buffer));
                        buffer.clear();
                    }
                }
            }
        }
        if (!buffer.isEmpty()) {
            chunkConsumer.accept(buffer);
        }
    }

    private void processChunk(List<ParsedCustomerRow> rows) {
        Map<String, ParsedCustomerRow> unique = new LinkedHashMap<>(rows.size() * 2);
        for (ParsedCustomerRow row : rows) {
            unique.put(row.externalId(), row);
        }
        List<CustomerStagingBulkInsertWriter.StagingRow> deduped = new ArrayList<>(unique.values()).stream()
            .map(this::toStagingRow)
            .toList();

        bulkInsertWriter.writeChunk(deduped);
    }

    private CustomerStagingBulkInsertWriter.StagingRow toStagingRow(ParsedCustomerRow parsed) {
        return new CustomerStagingBulkInsertWriter.StagingRow(
            parsed.externalId(),
            parsed.fullName(),
            parsed.email(),
            parsed.birthday(),
            parsed.username(),
            parsed.sex(),
            parsed.address()
        );
    }

    private ParsedCustomerRow parseLine(String line) {
        String[] columns = line.split(delimiterRegex, -1);
        if (columns.length < 7) {
            return null;
        }

        String externalId  = columns[0].trim();
        String username    = columns[1].trim();
        String fullName    = columns[2].trim();
        String sex         = columns[3].trim();
        String address     = columns[4].trim();
        String email       = columns[5].trim();
        String birthdayRaw = columns[6].trim();

        if (externalId.isBlank() || fullName.isBlank() || email.isBlank() || birthdayRaw.isBlank()) {
            return null;
        }

        if (!sex.equalsIgnoreCase("M") && !sex.equalsIgnoreCase("F")) {
            return null;
        }

        LocalDate birthday;
        try {
            birthday = LocalDate.parse(birthdayRaw, birthdayFormatter);
        } catch (DateTimeParseException ex) {
            return null;
        }

        return new ParsedCustomerRow(
            externalId,
            fullName,
            email,
            birthday,
            username.isBlank() ? null : username,
            sex.toUpperCase(),
            address.isBlank() ? null : address
        );
    }

    private void connectAndLogin(FTPClient ftpClient) throws IOException {
        ftpClient.connect(host, port);
        if (!FTPReply.isPositiveCompletion(ftpClient.getReplyCode())) {
            throw new IllegalStateException("Unable to connect to FTP server at " + host + ":" + port);
        }
        if (!ftpClient.login(ftpUsername, ftpPassword)) {
            throw new IllegalStateException("Unable to login to FTP server with configured credentials");
        }
        ftpClient.enterLocalPassiveMode();
        ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
    }

    private void disconnectQuietly(FTPClient ftpClient) {
        if (ftpClient.isConnected()) {
            try {
                ftpClient.logout();
            } catch (IOException ignored) {
            } finally {
                try {
                    ftpClient.disconnect();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private String resolveDelimiter(String delimiter) {
        if (delimiter == null || delimiter.isBlank()) {
            return "\t";
        }
        String normalized = delimiter.trim();
        if ("\\t".equals(normalized) || "tab".equalsIgnoreCase(normalized)) {
            return "\t";
        }
        return normalized;
    }

    private record ParsedCustomerRow(
        String externalId,
        String fullName,
        String email,
        LocalDate birthday,
        String username,
        String sex,
        String address
    ) {}
}
