package com.tapro.model;

import java.util.List;
import java.util.Map;

/**
 * Data siap-cetak untuk satu laporan JasperReports: nama templat (.jrxml di classpath), parameter, dan baris data.
 * Dibentuk oleh DAO (satu-satunya lapisan yang menjalankan SQL); lapisan laporan/View hanya mengisi dan menampilkannya.
 */
public record DataLaporan(String templat, String judul, Map<String, Object> parameter, List<Map<String, ?>> baris) {
}
