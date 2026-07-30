package com.dukaanx.billing.util;

import com.dukaanx.billing.entity.Invoice;
import com.dukaanx.billing.entity.InvoiceItem;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.shop.entity.Shop;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Component
public class InvoicePdfGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final String FONT_FAMILY = "NotoSans";

    public byte[] generate(Invoice invoice, Shop shop) {
        String html = buildHtml(invoice, shop);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf"),
                    FONT_FAMILY, 400, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Bold.ttf"),
                    FONT_FAMILY, 700, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to generate invoice PDF: " + ex.getMessage(),
                    "PDF_GENERATION_FAILED");
        }
    }

    private String buildHtml(Invoice invoice, Shop shop) {
        boolean gst = invoice.isGstInvoice();
        StringBuilder itemRows = new StringBuilder();
        int sn = 1;
        for (InvoiceItem item : invoice.getItems()) {
            String hsn = item.getProduct() != null ? item.getProduct().getHsnCode() : null;
            itemRows.append("<tr>")
                    .append(td(String.valueOf(sn++)))
                    .append(td(escape(item.getProductName())))
                    .append(gst ? td(hsn != null ? hsn : "-") : "")
                    .append(td(item.getQuantity() + " " + nullToDash(item.getUnit())))
                    .append(td(money(item.getUnitPrice())))
                    .append(td(money(item.getDiscountAmount())))
                    .append(gst ? td(item.getGstPercent() + "%") : "")
                    .append(gst ? td(money(item.getCgst().add(item.getSgst()).add(item.getIgst()))) : "")
                    .append(td(money(item.getTotalAmount())))
                    .append("</tr>");
        }

        String gstHeaderCols = gst
                ? "<th>HSN</th><th>Qty</th><th>Rate</th><th>Disc</th><th>GST%</th><th>GST Amt</th><th>Amount</th>"
                : "<th>Qty</th><th>Rate</th><th>Disc</th><th>Amount</th>";

        String gstSummary = gst
                ? "<div class=\"gst-summary\">"
                    + row("Taxable Amount", money(invoice.getTaxableAmount()))
                    + (invoice.getIgst().compareTo(BigDecimal.ZERO) > 0
                        ? row("IGST", money(invoice.getIgst()))
                        : row("CGST", money(invoice.getCgst())) + row("SGST", money(invoice.getSgst())))
                    + row("Total GST", money(invoice.getTotalGst()))
                + "</div>"
                : "";

        return """
                <html><head><meta charset="UTF-8"/><style>
                body { font-family: "NotoSans", sans-serif; font-size: 12px; color: #222; }
                .header { display: flex; justify-content: space-between; border-bottom: 2px solid #333; padding-bottom: 10px; }
                .shop-name { font-size: 20px; font-weight: bold; }
                .title { text-align: center; font-size: 16px; font-weight: bold; margin: 14px 0; text-transform: uppercase; }
                table { width: 100%%; border-collapse: collapse; margin-top: 10px; }
                th, td { border: 1px solid #999; padding: 5px 6px; font-size: 11px; text-align: left; }
                th { background: #f0f0f0; }
                .meta { display: flex; justify-content: space-between; margin-top: 10px; }
                .gst-summary { width: 260px; margin-left: auto; margin-top: 10px; }
                .gst-summary div { display: flex; justify-content: space-between; padding: 2px 0; }
                .grand-total { text-align: right; font-size: 14px; font-weight: bold; margin-top: 8px; }
                .footer { margin-top: 30px; font-size: 10px; color: #666; text-align: center; }
                </style></head><body>
                <div class="header">
                  <div>
                    <div class="shop-name">%s</div>
                    <div>%s</div>
                    <div>%s, %s</div>
                    <div>Mobile: %s%s</div>
                  </div>
                  <div style="text-align:right;">
                    %s
                  </div>
                </div>
                <div class="title">%s</div>
                <div class="meta">
                  <div>
                    <b>Bill To:</b><br/>
                    %s<br/>
                    %s
                    %s
                  </div>
                  <div style="text-align:right;">
                    <b>Invoice #:</b> %s<br/>
                    <b>Date:</b> %s<br/>
                    %s
                  </div>
                </div>
                <table>
                  <thead><tr><th>#</th><th>Item</th>%s</tr></thead>
                  <tbody>%s</tbody>
                </table>
                %s
                <div class="grand-total">Grand Total: %s</div>
                <div class="footer">This is a computer-generated invoice. Powered by DukaanX.</div>
                </body></html>
                """.formatted(
                        escape(shop.getShopName()),
                        escape(nullToDash(shop.getAddress())),
                        escape(nullToDash(shop.getCity())), escape(nullToDash(shop.getState())),
                        escape(nullToDash(shop.getMobile())),
                        StringUtils.hasText(shop.getGstNumber()) ? " | GSTIN: " + escape(shop.getGstNumber()) : "",
                        gst && StringUtils.hasText(shop.getGstNumber())
                                ? "<b>GSTIN:</b> " + escape(shop.getGstNumber()) : "",
                        gst ? "Tax Invoice" : "Invoice",
                        escape(invoice.getCustomerName()),
                        StringUtils.hasText(invoice.getCustomerMobile())
                                ? "Mobile: " + escape(invoice.getCustomerMobile()) + "<br/>" : "",
                        gst && StringUtils.hasText(invoice.getCustomerGst())
                                ? "GSTIN: " + escape(invoice.getCustomerGst()) : "",
                        escape(invoice.getInvoiceNumber()),
                        invoice.getInvoiceDate().format(DATE_FORMAT),
                        gst && StringUtils.hasText(invoice.getPlaceOfSupply())
                                ? "<b>Place of Supply:</b> " + escape(invoice.getPlaceOfSupply()) + "<br/>" : "",
                        gstHeaderCols,
                        itemRows,
                        gstSummary,
                        money(invoice.getGrandTotal())
                );
    }

    private String td(String value) {
        return "<td>" + value + "</td>";
    }

    private String row(String label, String value) {
        return "<div><span>" + label + "</span><span>" + value + "</span></div>";
    }

    private String money(BigDecimal amount) {
        return "₹" + (amount != null ? amount.toPlainString() : "0.00");
    }

    private String nullToDash(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }

    private String escape(String value) {
        return value == null ? "" : value
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
