package com.example.studymate.utils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

public final class ExcelUtils {
  public static final String[] NAMES = {"README", "HocPhan", "KetQuaHocTap", "KeHoach"};
  public static final String[][] HEADERS = {
    {"StudyMate_Template_v1"},
    {"MaHP", "TenHP", "SoTinChi", "TinhGPA"},
    {"MaHP", "HocKy", "LanHoc", "LoaiLanHoc", "DiemChu", "TrangThai"},
    {"MaHP", "HocKyDuKien", "DiemMucTieu"}
  };

  public static class Book extends LinkedHashMap<String, List<String[]>> {
    public Book() {
      for (int i = 0; i < NAMES.length; i++) {
        put(NAMES[i], new ArrayList<>());
        get(NAMES[i]).add(HEADERS[i].clone());
      }
      for (String instruction :
          new String[] {
            "Điền từ dòng 2. Giữ nguyên tên trang và tiêu đề.",
            "HocPhan: mã duy nhất, tín chỉ nguyên dương, TinhGPA = YES hoặc NO.",
            "HocKy dạng 2025-1. LanHoc bắt đầu từ 1 và tăng liên tục.",
            "LoaiLanHoc: FIRST, RETAKE, IMPROVEMENT. TrangThai: FINAL, PENDING, CANCELLED.",
            "FINAL cần điểm chữ. Để trống điểm nếu đang chờ hoặc đã hủy.",
            "KeHoach có thể để trống. Nhập điểm chữ mục tiêu. Chỉ nhập giá trị, không dùng công"
                + " thức.",
            "Hồ sơ và mục tiêu tốt nghiệp lưu riêng trên thiết bị."
          }) get("README").add(new String[] {instruction});
    }
  }

  static final String MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  static final String PKG = "http://schemas.openxmlformats.org/package/2006/relationships";

  static String escape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  static void part(ZipOutputStream z, String name, String xml) throws IOException {
    z.putNextEntry(new ZipEntry(name));
    z.write(xml.getBytes(StandardCharsets.UTF_8));
    z.closeEntry();
  }

  public static void write(OutputStream output, Book book) throws IOException {
    try (ZipOutputStream z = new ZipOutputStream(output)) {
      StringBuilder types =
          new StringBuilder(
              "<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default"
                  + " Extension='rels'"
                  + " ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default"
                  + " Extension='xml' ContentType='application/xml'/><Override"
                  + " PartName='/xl/workbook.xml'"
                  + " ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml'/>");
      StringBuilder workbook =
          new StringBuilder("<workbook xmlns='" + MAIN + "' xmlns:r='" + REL + "'><sheets>");
      StringBuilder rels = new StringBuilder("<Relationships xmlns='" + PKG + "'>");
      for (int i = 0; i < NAMES.length; i++) {
        int id = i + 1;
        String path = "worksheets/sheet" + id + ".xml";
        types.append(
            "<Override PartName='/xl/"
                + path
                + "' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml'/>");
        workbook.append(
            "<sheet name='" + NAMES[i] + "' sheetId='" + id + "' r:id='rId" + id + "'/>");
        rels.append(
            "<Relationship Id='rId"
                + id
                + "' Type='"
                + REL
                + "/worksheet' Target='"
                + path
                + "'/>");
        StringBuilder sheet = new StringBuilder("<worksheet xmlns='" + MAIN + "'><cols>");
        for (int col = 0; col < HEADERS[i].length; col++)
          sheet.append(
              "<col min='"
                  + (col + 1)
                  + "' max='"
                  + (col + 1)
                  + "' width='"
                  + (i == 0 ? 100 : i == 1 && col == 1 ? 36 : 19)
                  + "' customWidth='1'/>");
        sheet.append("</cols><sheetData>");
        int row = 0;
        for (String[] cells : book.get(NAMES[i])) {
          sheet.append("<row r='" + (++row) + "'>");
          for (int c = 0; c < cells.length; c++)
            sheet.append(
                "<c r='"
                    + (char) ('A' + c)
                    + row
                    + "' t='inlineStr'><is><t xml:space='preserve'>"
                    + escape(cells[c])
                    + "</t></is></c>");
          sheet.append("</row>");
        }
        part(z, "xl/" + path, sheet + "</sheetData></worksheet>");
      }
      part(z, "[Content_Types].xml", types + "</Types>");
      part(
          z,
          "_rels/.rels",
          "<Relationships xmlns='"
              + PKG
              + "'><Relationship Id='rId1' Type='"
              + REL
              + "/officeDocument' Target='xl/workbook.xml'/></Relationships>");
      part(z, "xl/workbook.xml", workbook + "</sheets></workbook>");
      part(z, "xl/_rels/workbook.xml.rels", rels + "</Relationships>");
    }
  }

  private static Document xml(Map<String, byte[]> entries, String path) throws Exception {
    byte[] bytes = entries.get(path);
    if (bytes == null) throw new IOException("Thiếu thành phần XLSX: " + path);
    String content = new String(bytes, StandardCharsets.UTF_8);
    if (content.indexOf(0) >= 0 || content.contains("<!DOCTYPE") || content.contains("<!ENTITY"))
      throw new IOException("XML không hợp lệ");
    DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
    f.setNamespaceAware(true);
    return f.newDocumentBuilder().parse(new InputSource(new StringReader(content)));
  }

  static String textNodes(Element e, String name) {
    StringBuilder value = new StringBuilder();
    NodeList nodes = e.getElementsByTagNameNS("*", name);
    for (int i = 0; i < nodes.getLength(); i++) value.append(nodes.item(i).getTextContent());
    return value.toString();
  }

  public static Book read(InputStream input) throws Exception {
    Map<String, byte[]> entries = new HashMap<>();
    try (ZipInputStream z = new ZipInputStream(input)) {
      int total = 0;
      byte[] buffer = new byte[8192];
      ZipEntry e;
      while ((e = z.getNextEntry()) != null) {
        String key = e.getName();
        if (key.toLowerCase(Locale.ROOT).contains("vbaproject") || entries.size() > 256)
          throw new IOException("Tệp có macro hoặc quá nhiều thành phần");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int n;
        while ((n = z.read(buffer)) != -1) {
          total += n;
          if (total > 8 * 1024 * 1024) throw new IOException("Tệp vượt giới hạn 8 MiB giải nén");
          out.write(buffer, 0, n);
        }
        if (entries.put(key, out.toByteArray()) != null)
          throw new IOException("Trùng thành phần XLSX");
      }
    }
    if (new String(entries.getOrDefault("[Content_Types].xml", new byte[0]), StandardCharsets.UTF_8)
        .toLowerCase(Locale.ROOT)
        .contains("macroenabled")) throw new IOException("Tệp có macro");
    List<String> strings = new ArrayList<>();
    if (entries.containsKey("xl/sharedStrings.xml")) {
      NodeList list = xml(entries, "xl/sharedStrings.xml").getElementsByTagNameNS("*", "si");
      for (int i = 0; i < list.getLength(); i++)
        strings.add(textNodes((Element) list.item(i), "t"));
    }
    Map<String, String> links = new HashMap<>();
    NodeList relations =
        xml(entries, "xl/_rels/workbook.xml.rels").getElementsByTagNameNS("*", "Relationship");
    for (int i = 0; i < relations.getLength(); i++) {
      Element e = (Element) relations.item(i);
      links.put(e.getAttribute("Id"), e.getAttribute("Target"));
    }
    NodeList sheets = xml(entries, "xl/workbook.xml").getElementsByTagNameNS("*", "sheet");
    Book book = new Book();
    book.clear();
    for (int i = 0; i < sheets.getLength(); i++) {
      Element info = (Element) sheets.item(i);
      String name = info.getAttribute("name");
      int index = Arrays.asList(NAMES).indexOf(name);
      if (index < 0 || book.containsKey(name)) throw new IOException("Trang không hợp lệ: " + name);
      String target = links.get(info.getAttributeNS(REL, "id"));
      if (target == null) throw new IOException("Thiếu liên kết trang " + name);
      Document doc = xml(entries, target.startsWith("/") ? target.substring(1) : "xl/" + target);
      List<String[]> rows = new ArrayList<>();
      book.put(name, rows);
      NodeList list = doc.getElementsByTagNameNS("*", "row");
      for (int k = 0; k < list.getLength(); k++) {
        Element row = (Element) list.item(k);
        int line = Integer.parseInt(row.getAttribute("r"));
        if (line <= rows.size() || line > 10000)
          throw new IOException(name + ": số dòng không hợp lệ");
        while (rows.size() < line - 1) rows.add(new String[0]);
        String[] cells = new String[HEADERS[index].length];
        Arrays.fill(cells, "");
        NodeList values = row.getElementsByTagNameNS("*", "c");
        for (int c = 0; c < values.getLength(); c++) {
          Element cell = (Element) values.item(c);
          String ref = cell.getAttribute("r"), type = cell.getAttribute("t");
          if (cell.getElementsByTagNameNS("*", "f").getLength() > 0)
            throw new IOException(name + "!" + ref + ": công thức");
          String v = type.equals("inlineStr") ? textNodes(cell, "t") : textNodes(cell, "v");
          if (type.equals("s")) v = strings.get(Integer.parseInt(v));
          if (v.trim().isEmpty()) continue;
          if (!ref.matches("[A-Z][0-9]+")
              || ref.charAt(0) - 'A' >= cells.length
              || !Arrays.asList("", "n", "inlineStr", "s", "str").contains(type))
            throw new IOException(name + "!" + ref + ": cột hoặc kiểu dữ liệu không hợp lệ");
          int column = ref.charAt(0) - 'A';
          if (!ref.substring(1).equals(Integer.toString(line)) || !cells[column].isEmpty())
            throw new IOException(name + "!" + ref + ": tọa độ ô không hợp lệ");
          if (line > 1
              && (index == 1 || index == 2)
              && column == 2
              && (type.isEmpty() || type.equals("n"))) {
            try {
              v = Integer.toString(new java.math.BigDecimal(v).intValueExact());
            } catch (ArithmeticException | NumberFormatException e) {
              throw new IOException(name + "!" + ref + ": cần số nguyên");
            }
          }
          cells[column] = v.trim();
        }
        rows.add(cells);
      }
      if (rows.isEmpty() || !Arrays.equals(rows.get(0), HEADERS[index]))
        throw new IOException(name + "!1: sai phiên bản hoặc tiêu đề");
    }
    if (book.size() != 4) throw new IOException("Cần đủ bốn trang StudyMate v1");
    return book;
  }
}
