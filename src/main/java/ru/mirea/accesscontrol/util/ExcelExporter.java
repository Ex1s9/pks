package ru.mirea.accesscontrol.util;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.Zone;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ExcelExporter {

    private ExcelExporter() {
    }

    public static Path export(
            Path file,
            List<AppUser> users,
            List<Zone> zones,
            List<Request> requests,
            List<Access> accesses
    ) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            writeUsers(workbook.createSheet("Пользователи"), users);
            writeZones(workbook.createSheet("Зоны"), zones);
            writeRequests(workbook.createSheet("Заявки"), requests);
            writeAccesses(workbook.createSheet("Доступы"), accesses);
            try (OutputStream output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }
        return file.toAbsolutePath();
    }

    private static void writeUsers(Sheet sheet, List<AppUser> users) {
        header(sheet, "id", "role_id", "first_name", "last_name", "middle_name");
        int rowIndex = 1;
        for (AppUser user : users) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(user.getId());
            row.createCell(1).setCellValue(user.getRoleId());
            row.createCell(2).setCellValue(user.getFirstName());
            row.createCell(3).setCellValue(user.getLastName());
            row.createCell(4).setCellValue(user.getMiddleName());
        }
    }

    private static void writeZones(Sheet sheet, List<Zone> zones) {
        header(sheet, "id", "name", "type");
        int rowIndex = 1;
        for (Zone zone : zones) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(zone.getId());
            row.createCell(1).setCellValue(zone.getName());
            row.createCell(2).setCellValue(zone.getType());
        }
    }

    private static void writeRequests(Sheet sheet, List<Request> requests) {
        header(sheet, "id", "status", "recipient_id", "requester_id");
        int rowIndex = 1;
        for (Request request : requests) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(request.getId());
            row.createCell(1).setCellValue(request.getStatus().name());
            row.createCell(2).setCellValue(request.getRecipientId());
            row.createCell(3).setCellValue(request.getRequesterId());
        }
    }

    private static void writeAccesses(Sheet sheet, List<Access> accesses) {
        header(sheet, "id", "zone_id", "request_id", "expires_at");
        int rowIndex = 1;
        for (Access access : accesses) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(access.getId());
            row.createCell(1).setCellValue(access.getZoneId());
            row.createCell(2).setCellValue(access.getRequestId());
            row.createCell(3).setCellValue(access.getExpiresAt() == null ? "" : access.getExpiresAt().toString());
        }
    }

    public static Path exportVisibleRequests(Path file, List<List<String>> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Заявки");
            header(sheet, "Номер", "Статус", "Заявитель", "Согласующий", "Зоны");
            int rowIndex = 1;
            for (List<String> values : rows) {
                Row row = sheet.createRow(rowIndex++);
                for (int column = 0; column < values.size(); column++) {
                    row.createCell(column).setCellValue(values.get(column));
                }
            }
            sheet.setColumnWidth(0, 12 * 256);
            sheet.setColumnWidth(1, 18 * 256);
            sheet.setColumnWidth(2, 32 * 256);
            sheet.setColumnWidth(3, 32 * 256);
            sheet.setColumnWidth(4, 48 * 256);
            try (OutputStream output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }
        return file.toAbsolutePath();
    }

    private static void header(Sheet sheet, String... titles) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            row.createCell(i).setCellValue(titles[i]);
        }
    }
}
