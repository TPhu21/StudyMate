package com.example.studymate;

import static org.junit.Assert.*;

import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.junit.Test;

public class WorkbookTest {
  private Path fixture(String name) {
    Path path = Paths.get(name);
    return Files.exists(path) ? path : Paths.get("..", name);
  }

  @Test
  public void deliveredDemoAndTemplate() throws Exception {
    try (InputStream in = Files.newInputStream(fixture("StudyMate_Template_v1.xlsx"))) {
      ExcelUtils.Book template = ExcelUtils.read(in);
      for (int i = 1; i < 4; i++) assertEquals(1, template.get(ExcelUtils.NAMES[i]).size());
    }
    ExcelUtils.Book demo;
    try (InputStream in = Files.newInputStream(fixture("StudyMate_Demo.xlsx"))) {
      demo = ExcelUtils.read(in);
    }
    Map<String, Course> courses = new HashMap<>();
    for (String[] r : demo.get("HocPhan").subList(1, 6))
      courses.put(r[0], new Course(r[0], r[1], Integer.parseInt(r[2]), r[3].equals("YES")));
    for (String[] r : demo.get("KetQuaHocTap").subList(1, 8))
      courses
          .get(r[0])
          .attempts
          .add(new CourseAttempt(r[1], Integer.parseInt(r[2]), r[3], r[4], r[5]));
    GpaUtils rules = new GpaUtils(true, false);
    for (int i = 0; i < GpaUtils.LETTERS.length; i++)
      rules.addGrade(GpaUtils.LETTERS[i], GpaUtils.MINIMUM[i], GpaUtils.POINTS[i]);
    GpaUtils.Stats actual = rules.calculate(courses.values(), null, Collections.emptyMap());
    assertEquals(3.5, actual.gpa(), 0);
    assertEquals(7, actual.earned);
    assertEquals(6, actual.denominator);
    assertEquals(1, actual.failed);
    assertEquals(1, rules.calculate(courses.values(), "2025-1", Collections.emptyMap()).gpa(), 0);
    assertEquals(
        2.625, rules.calculate(courses.values(), "2025-2", Collections.emptyMap()).gpa(), 0);
    assertEquals(
        3.375,
        rules.calculate(courses.values(), null, Collections.singletonMap("MA01", "B")).gpa(),
        0);
  }

  byte[] changed(String part, String before, String after) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (ZipInputStream in =
            new ZipInputStream(Files.newInputStream(fixture("StudyMate_Demo.xlsx")));
        ZipOutputStream zip = new ZipOutputStream(out)) {
      ZipEntry e;
      while ((e = in.getNextEntry()) != null) {
        String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        if (e.getName().equals(part)) {
          assertTrue(content.contains(before));
          content = content.replace(before, after);
        }
        zip.putNextEntry(new ZipEntry(e.getName()));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
      }
    }
    return out.toByteArray();
  }

  @Test
  public void rejectsFormula() throws Exception {
    byte[] bytes =
        changed(
            "xl/worksheets/sheet2.xml",
            "<is><t xml:space='preserve'>3</t></is>",
            "<f>1+2</f><v>3</v>");
    IOException e =
        assertThrows(IOException.class, () -> ExcelUtils.read(new ByteArrayInputStream(bytes)));
    assertTrue(e.getMessage().contains("HocPhan!C2"));
  }

  @Test
  public void rejectsMacroType() throws Exception {
    byte[] bytes =
        changed(
            "[Content_Types].xml",
            "spreadsheetml.sheet.main+xml",
            "ms-excel.sheet.macroEnabled.main+xml");
    assertThrows(IOException.class, () -> ExcelUtils.read(new ByteArrayInputStream(bytes)));
  }
}
