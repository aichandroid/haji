import re
import os
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn

def parse_inline_markdown(text):
    tokens = []
    pattern = re.compile(r"(\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|\*(.+?)\*)")
    pos = 0
    for m in pattern.finditer(text):
        start, end = m.span()
        if start > pos:
            tokens.append((text[pos:start], False, False))
        full = m.group(1)
        if full.startswith("***") and full.endswith("***"):
            tokens.append((m.group(2), True, True))
        elif full.startswith("**") and full.endswith("**"):
            tokens.append((m.group(3), True, False))
        elif full.startswith("*") and full.endswith("*"):
            tokens.append((m.group(4), False, True))
        pos = end
    if pos < len(text):
        tokens.append((text[pos:], False, False))
    return tokens

def add_formatted_runs(paragraph, tokens, base_color=RGBColor(30, 41, 59), base_size=Pt(10.5), font_name="Calibri"):
    for text, is_bold, is_italic in tokens:
        run = paragraph.add_run(text)
        run.font.name = font_name
        run.font.size = base_size
        run.font.bold = is_bold
        run.font.italic = is_italic
        run.font.color.rgb = base_color

def set_cell_background(cell, fill_hex):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{fill_hex}"/>')
    tcPr.append(shd)

def set_cell_margins(cell, top=140, bottom=140, left=200, right=200):
    tcPr = cell._tc.get_or_add_tcPr()
    tcMar = parse_xml(f'''
        <w:tcMar {nsdecls("w")}>
            <w:top w:w="{top}" w:type="dxa"/>
            <w:bottom w:w="{bottom}" w:type="dxa"/>
            <w:left w:w="{left}" w:type="dxa"/>
            <w:right w:w="{right}" w:type="dxa"/>
        </w:tcMar>
    ''')
    tcPr.append(tcMar)

def set_callout_borders(cell, color_hex="14532D", sz="36"):
    tcPr = cell._tc.get_or_add_tcPr()
    tcBorders = parse_xml(f'''
        <w:tcBorders {nsdecls("w")}>
            <w:top w:val="none"/>
            <w:left w:val="single" w:sz="{sz}" w:space="0" w:color="{color_hex}"/>
            <w:bottom w:val="none"/>
            <w:right w:val="none"/>
        </w:tcBorders>
    ''')
    tcPr.append(tcBorders)

def set_box_borders(cell, border_color="86EFAC", left_color="166534", sz="8", left_sz="24"):
    tcPr = cell._tc.get_or_add_tcPr()
    tcBorders = parse_xml(f'''
        <w:tcBorders {nsdecls("w")}>
            <w:top w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
            <w:left w:val="single" w:sz="{left_sz}" w:space="0" w:color="{left_color}"/>
            <w:bottom w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
            <w:right w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
        </w:tcBorders>
    ''')
    tcPr.append(tcBorders)

def set_table_borders(table, border_color="CBD5E1", sz="6"):
    tblPr = table._tbl.tblPr
    tblBorders = parse_xml(f'''
        <w:tblBorders {nsdecls("w")}>
            <w:top w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
            <w:left w:val="none"/>
            <w:bottom w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
            <w:right w:val="none"/>
            <w:insideH w:val="single" w:sz="{sz}" w:space="0" w:color="{border_color}"/>
            <w:insideV w:val="none"/>
        </w:tblBorders>
    ''')
    tblPr.append(tblBorders)

def add_page_number_field(run):
    fldSimple = OxmlElement("w:fldSimple")
    fldSimple.set(qn("w:instr"), "PAGE")
    run._r.append(fldSimple)

def add_numpages_field(run):
    fldSimple = OxmlElement("w:fldSimple")
    fldSimple.set(qn("w:instr"), "NUMPAGES")
    run._r.append(fldSimple)

def create_document(md_path, docx_path):
    doc = docx.Document()
    
    # Configure default styles
    for s_name in ['Normal', 'List Bullet', 'List Bullet 2', 'List Bullet 3']:
        if s_name in doc.styles:
            st = doc.styles[s_name]
            st.font.name = "Calibri"
            st.font.color.rgb = RGBColor(30, 41, 59)
            
    # Page setup - A4 with 1 inch (2.54 cm) margins
    section = doc.sections[0]
    section.page_width = Inches(8.27)
    section.page_height = Inches(11.69)
    section.top_margin = Inches(1.0)
    section.bottom_margin = Inches(1.0)
    section.left_margin = Inches(1.0)
    section.right_margin = Inches(1.0)
    section.header_distance = Inches(0.5)
    section.footer_distance = Inches(0.5)
    section.different_first_page_header_footer = True
    
    # Header for regular pages
    header = section.header
    hp = header.paragraphs[0]
    hp.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    hrun = hp.add_run("Ringkasan Gabungan Materi Haji dan Umrah (Revisi)")
    hrun.font.name = "Calibri"
    hrun.font.size = Pt(8.5)
    hrun.font.color.rgb = RGBColor(100, 116, 139)
    
    # Footer for regular pages
    footer = section.footer
    tbl_footer = footer.add_table(rows=1, cols=2, width=Inches(6.27))
    tbl_footer.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell_f_left = tbl_footer.cell(0, 0)
    cell_f_right = tbl_footer.cell(0, 1)
    cell_f_left.width = Inches(4.2)
    cell_f_right.width = Inches(2.07)
    
    fp_left = cell_f_left.paragraphs[0]
    fp_left.paragraph_format.space_before = Pt(0)
    fp_left.paragraph_format.space_after = Pt(0)
    r_f1 = fp_left.add_run("Panduan Manasik Selaras Sunnah Nabi ﷺ")
    r_f1.font.name = "Calibri"
    r_f1.font.size = Pt(8.5)
    r_f1.font.color.rgb = RGBColor(100, 116, 139)
    
    fp_right = cell_f_right.paragraphs[0]
    fp_right.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    fp_right.paragraph_format.space_before = Pt(0)
    fp_right.paragraph_format.space_after = Pt(0)
    r_f2 = fp_right.add_run("Halaman ")
    r_f2.font.name = "Calibri"
    r_f2.font.size = Pt(8.5)
    r_f2.font.color.rgb = RGBColor(100, 116, 139)
    r_f3 = fp_right.add_run()
    r_f3.font.name = "Calibri"
    r_f3.font.size = Pt(8.5)
    r_f3.font.color.rgb = RGBColor(100, 116, 139)
    add_page_number_field(r_f3)
    r_f4 = fp_right.add_run(" dari ")
    r_f4.font.name = "Calibri"
    r_f4.font.size = Pt(8.5)
    r_f4.font.color.rgb = RGBColor(100, 116, 139)
    r_f5 = fp_right.add_run()
    r_f5.font.name = "Calibri"
    r_f5.font.size = Pt(8.5)
    r_f5.font.color.rgb = RGBColor(100, 116, 139)
    add_numpages_field(r_f5)
    
    # Read Markdown lines
    with open(md_path, "r", encoding="utf-8") as f:
        raw_lines = [l.rstrip("\r\n") for l in f]
        
    i = 0
    n = len(raw_lines)
    
    default_toc_descs = {
        "Bagian D": "D1 Persiapan ke Mina · D2 Ihram haji & berangkat ke Mina · D3 Ibadah & mabit di Mina",
        "Bagian E": "E1 Berangkat ke Arafah & persiapan · E2 Khutbah & jamak Zuhur-Asar · E3 Wukuf · E4 Doa & zikir · E5 Bertolak",
        "Bagian F": "F1 Perjalanan ke Muzdalifah · F2 Jamak takhir Magrib-Isya · F3 Mabit & kerikil · F4 Subuh & Masy'aril Haram",
        "Bagian G": "G1 Amalan hari Nahar · G2 Jumrah Aqabah · G3 Menyembelih hadyu · G4 Cukur rambut · G5 Tawaf ifadah & sa'i",
        "Bagian H": "H1 Mabit di Mina · H2 Melontar 3 jumrah · H3 Nafar awal · H4 Nafar tsani · H5 Tanya jawab haid",
        "Bagian J": "Ukhuwah rombongan, saling tolong-menolong, berlapang dada, dan keikhlasan ibadah"
    }

    while i < n:
        line = raw_lines[i]
        s = line.strip()
        
        if not s:
            i += 1
            continue
            
        # 1. Main Document Title
        if s.startswith("# "):
            title_text = s[2:].strip()
            
            # Badge pill
            p_badge = doc.add_paragraph()
            p_badge.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_badge.paragraph_format.space_before = Pt(8)
            p_badge.paragraph_format.space_after = Pt(4)
            r_badge = p_badge.add_run("DOKUMEN RESMI PANDUAN MANASIK HAJI & UMRAH 1448 H / 2027 M")
            r_badge.font.name = "Calibri"
            r_badge.font.size = Pt(9.5)
            r_badge.font.bold = True
            r_badge.font.color.rgb = RGBColor(22, 101, 52)
            
            # Title
            p_title = doc.add_paragraph()
            p_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_title.paragraph_format.space_before = Pt(4)
            p_title.paragraph_format.space_after = Pt(4)
            r_t = p_title.add_run(title_text)
            r_t.font.name = "Calibri"
            r_t.font.size = Pt(21)
            r_t.font.bold = True
            r_t.font.color.rgb = RGBColor(20, 83, 45)
            
            # Subtitle
            p_sub = doc.add_paragraph()
            p_sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_sub.paragraph_format.space_before = Pt(0)
            p_sub.paragraph_format.space_after = Pt(14)
            r_sub = p_sub.add_run("Tuntunan Otentik Sesuai Sunnah Nabi Muhammad ﷺ & Fatwa Ulama Terpercaya\n(Muslim.or.id · Almanhaj.or.id · Rumaysho.com)")
            r_sub.font.name = "Calibri"
            r_sub.font.size = Pt(10)
            r_sub.font.italic = True
            r_sub.font.color.rgb = RGBColor(71, 85, 105)
            
            i += 1
            continue
            
        # 2. Blockquote (Catatan Revisi & Penyusunan)
        if s.startswith("> "):
            blockquote_lines = []
            while i < n and (raw_lines[i].strip().startswith("> ") or raw_lines[i].strip() == ">"):
                bl = raw_lines[i].strip()
                if bl.startswith("> "):
                    blockquote_lines.append(bl[2:].strip())
                i += 1
                
            # Render Callout Box
            callout_tbl = doc.add_table(rows=1, cols=1)
            callout_tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
            cell = callout_tbl.cell(0, 0)
            cell.width = Inches(6.27)
            set_cell_background(cell, "F0FDF4")
            set_cell_margins(cell, top=140, bottom=140, left=180, right=180)
            set_callout_borders(cell, color_hex="14532D", sz="36")
            
            first_p = cell.paragraphs[0]
            first_p.paragraph_format.space_before = Pt(0)
            first_p.paragraph_format.space_after = Pt(3)
            
            for idx, bline in enumerate(blockquote_lines):
                if idx == 0:
                    cp = first_p
                else:
                    cp = cell.add_paragraph()
                    
                if bline.startswith("**") and bline.endswith("**"):
                    header_text = bline.replace("**", "").upper()
                    r_ch = cp.add_run(header_text)
                    r_ch.font.name = "Calibri"
                    r_ch.font.size = Pt(10)
                    r_ch.font.bold = True
                    r_ch.font.color.rgb = RGBColor(20, 83, 45)
                    cp.paragraph_format.space_after = Pt(4)
                elif bline.startswith("- "):
                    item_text = bline[2:].strip()
                    tokens = parse_inline_markdown(item_text)
                    cp.paragraph_format.left_indent = Inches(0.22)
                    cp.paragraph_format.first_line_indent = Inches(-0.16)
                    cp.paragraph_format.space_before = Pt(1)
                    cp.paragraph_format.space_after = Pt(2)
                    cp.paragraph_format.line_spacing = 1.15
                    
                    r_bullet = cp.add_run("•  ")
                    r_bullet.font.name = "Calibri"
                    r_bullet.font.size = Pt(9.0)
                    r_bullet.font.bold = True
                    r_bullet.font.color.rgb = RGBColor(22, 101, 52)
                    
                    add_formatted_runs(cp, tokens, base_color=RGBColor(30, 41, 59), base_size=Pt(9.0))
                else:
                    tokens = parse_inline_markdown(bline)
                    cp.paragraph_format.space_after = Pt(2.5)
                    cp.paragraph_format.line_spacing = 1.15
                    add_formatted_runs(cp, tokens, base_color=RGBColor(30, 41, 59), base_size=Pt(9.0))
            
            p_spacer = doc.add_paragraph()
            p_spacer.paragraph_format.space_before = Pt(0)
            p_spacer.paragraph_format.space_after = Pt(8)
            continue
            
        # 3. Table of Contents (## Daftar Isi)
        if s == "## Daftar Isi":
            p_toc_head = doc.add_paragraph()
            p_toc_head.paragraph_format.space_before = Pt(12)
            p_toc_head.paragraph_format.space_after = Pt(2)
            r_th = p_toc_head.add_run("Daftar Isi Rangkaian Manasik")
            r_th.font.name = "Calibri"
            r_th.font.size = Pt(13)
            r_th.font.bold = True
            r_th.font.color.rgb = RGBColor(20, 83, 45)
            
            p_toc_sub = doc.add_paragraph()
            p_toc_sub.paragraph_format.space_before = Pt(0)
            p_toc_sub.paragraph_format.space_after = Pt(8)
            r_ts = p_toc_sub.add_run("Struktur 10 Bagian Pembahasan Manasik Haji Tamattu' Sesuai Sunnah")
            r_ts.font.name = "Calibri"
            r_ts.font.size = Pt(9.0)
            r_ts.font.italic = True
            r_ts.font.color.rgb = RGBColor(100, 116, 139)
            
            # Read bullet items under TOC
            i += 1
            toc_items = []
            while i < n:
                cur_line = raw_lines[i]
                cur_s = cur_line.strip()
                if not cur_s:
                    i += 1
                    continue
                if cur_s.startswith("---") or cur_s.startswith("## "):
                    break
                if cur_s.startswith("- "):
                    m = re.match(r"^-\s*\*\*(.+?)\*\*(?::\s*(.+))?$", cur_s)
                    if m:
                        b_title = m.group(1).strip()
                        b_desc = m.group(2).strip() if m.group(2) else ""
                        if not b_desc:
                            prefix = b_title.split("—")[0].strip()
                            b_desc = default_toc_descs.get(prefix, "-")
                        toc_items.append((b_title, b_desc))
                i += 1
                
            # Build Table for TOC
            toc_tbl = doc.add_table(rows=len(toc_items) + 1, cols=2)
            toc_tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
            set_table_borders(toc_tbl, border_color="CBD5E1", sz="6")
            
            # Header Row
            hdr_cells = toc_tbl.rows[0].cells
            hdr_cells[0].width = Inches(2.2)
            hdr_cells[1].width = Inches(4.07)
            set_cell_background(hdr_cells[0], "14532D")
            set_cell_background(hdr_cells[1], "14532D")
            set_cell_margins(hdr_cells[0], top=80, bottom=80, left=120, right=120)
            set_cell_margins(hdr_cells[1], top=80, bottom=80, left=120, right=120)
            
            p_h1 = hdr_cells[0].paragraphs[0]
            p_h1.paragraph_format.space_before = Pt(0)
            p_h1.paragraph_format.space_after = Pt(0)
            rh1 = p_h1.add_run("BAGIAN / TAHAPAN")
            rh1.font.name = "Calibri"
            rh1.font.size = Pt(9.0)
            rh1.font.bold = True
            rh1.font.color.rgb = RGBColor(255, 255, 255)
            
            p_h2 = hdr_cells[1].paragraphs[0]
            p_h2.paragraph_format.space_before = Pt(0)
            p_h2.paragraph_format.space_after = Pt(0)
            rh2 = p_h2.add_run("POKOK MATERI PEMBAHASAN")
            rh2.font.name = "Calibri"
            rh2.font.size = Pt(9.0)
            rh2.font.bold = True
            rh2.font.color.rgb = RGBColor(255, 255, 255)
            
            # Data Rows
            for r_idx, (b_title, b_desc) in enumerate(toc_items, start=1):
                row_cells = toc_tbl.rows[r_idx].cells
                row_cells[0].width = Inches(2.2)
                row_cells[1].width = Inches(4.07)
                
                bg_color = "F8FAFC" if r_idx % 2 == 1 else "FFFFFF"
                set_cell_background(row_cells[0], bg_color)
                set_cell_background(row_cells[1], bg_color)
                set_cell_margins(row_cells[0], top=60, bottom=60, left=120, right=120)
                set_cell_margins(row_cells[1], top=60, bottom=60, left=120, right=120)
                
                # Title Col
                pt = row_cells[0].paragraphs[0]
                pt.paragraph_format.space_before = Pt(0)
                pt.paragraph_format.space_after = Pt(0)
                rt = pt.add_run(b_title)
                rt.font.name = "Calibri"
                rt.font.size = Pt(8.5)
                rt.font.bold = True
                rt.font.color.rgb = RGBColor(20, 83, 45)
                
                # Desc Col
                pd = row_cells[1].paragraphs[0]
                pd.paragraph_format.space_before = Pt(0)
                pd.paragraph_format.space_after = Pt(0)
                pd.paragraph_format.line_spacing = 1.15
                rd = pd.add_run(b_desc)
                rd.font.name = "Calibri"
                rd.font.size = Pt(8.5)
                rd.font.color.rgb = RGBColor(51, 65, 85)
                
            continue
            
        # 4. Horizontal Rule (---)
        if s.startswith("---"):
            i += 1
            continue
            
        # 5. Major Section Banner (## BAGIAN ...)
        if s.startswith("## BAGIAN "):
            bagian_text = s[3:].strip()
            
            # Page break before each major section
            doc.add_page_break()
            
            # Shaded Banner Table
            banner_tbl = doc.add_table(rows=1, cols=1)
            banner_tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
            b_cell = banner_tbl.cell(0, 0)
            b_cell.width = Inches(6.27)
            set_cell_background(b_cell, "14532D")
            set_cell_margins(b_cell, top=140, bottom=140, left=180, right=180)
            
            bp = b_cell.paragraphs[0]
            bp.paragraph_format.space_before = Pt(2)
            bp.paragraph_format.space_after = Pt(2)
            brun = bp.add_run(bagian_text)
            brun.font.name = "Calibri"
            brun.font.size = Pt(13)
            brun.font.bold = True
            brun.font.color.rgb = RGBColor(255, 255, 255)
            
            p_post = doc.add_paragraph()
            p_post.paragraph_format.space_before = Pt(0)
            p_post.paragraph_format.space_after = Pt(8)
            
            i += 1
            continue
            
        # 6. Subsections (### ...)
        if s.startswith("### "):
            h3_text = s[4:].strip()
            tokens = parse_inline_markdown(h3_text)
            
            p_h3 = doc.add_paragraph()
            p_h3.paragraph_format.space_before = Pt(13)
            p_h3.paragraph_format.space_after = Pt(4)
            p_h3.paragraph_format.keep_with_next = True
            add_formatted_runs(p_h3, tokens, base_color=RGBColor(22, 101, 52), base_size=Pt(12), font_name="Calibri")
            for r in p_h3.runs:
                r.font.bold = True
            i += 1
            continue
            
        # 7. Standalone Bold Subheader (**...**)
        if s.startswith("**") and s.endswith("**") and len(s) > 4:
            sub_text = s[2:-2].strip()
            p_subh = doc.add_paragraph()
            p_subh.paragraph_format.space_before = Pt(9)
            p_subh.paragraph_format.space_after = Pt(2.5)
            p_subh.paragraph_format.keep_with_next = True
            
            r_sh = p_subh.add_run(sub_text)
            r_sh.font.name = "Calibri"
            r_sh.font.size = Pt(11)
            r_sh.font.bold = True
            r_sh.font.color.rgb = RGBColor(15, 118, 110) # Teal accent
            i += 1
            continue
            
        # 8. Arabic Block Detection
        if any('\u0600' <= c <= '\u06FF' for c in line):
            arabic_text = s
            i += 1
            
            detail_lines = []
            while i < n:
                next_l = raw_lines[i]
                next_s = next_l.strip()
                if not next_s:
                    i += 1
                    continue
                # If next is bullet, heading, or new arabic, stop
                if next_s.startswith("-") or next_s.startswith("#") or any('\u0600' <= c <= '\u06FF' for c in next_s):
                    break
                detail_lines.append(next_s)
                i += 1
                
            # Render Doa Card Table
            doa_tbl = doc.add_table(rows=1, cols=1)
            doa_tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
            doa_cell = doa_tbl.cell(0, 0)
            doa_cell.width = Inches(6.27)
            set_cell_background(doa_cell, "F0FDF4")
            set_cell_margins(doa_cell, top=140, bottom=140, left=180, right=180)
            set_box_borders(doa_cell, border_color="86EFAC", left_color="166534", sz="8", left_sz="24")
            
            # Arabic Paragraph
            p_ar = doa_cell.paragraphs[0]
            p_ar.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p_ar.paragraph_format.space_before = Pt(4)
            p_ar.paragraph_format.space_after = Pt(6)
            p_ar.paragraph_format.line_spacing = 1.35
            
            r_ar = p_ar.add_run(arabic_text)
            r_ar.font.name = "Traditional Arabic"
            r_ar.font.size = Pt(16.5)
            r_ar.font.bold = True
            r_ar.font.color.rgb = RGBColor(15, 23, 42)
            
            # OpenXML RTL & Arabic Font Attributes
            rPr = r_ar._r.get_or_add_rPr()
            ns = nsdecls("w")
            rFonts = parse_xml(f'<w:rFonts {ns} w:ascii="Traditional Arabic" w:hAnsi="Traditional Arabic" w:cs="Traditional Arabic"/>')
            rPr.append(rFonts)
            rtl = parse_xml(f'<w:rtl {ns}/>')
            rPr.append(rtl)
            
            # Transliteration & Translation Details
            for det in detail_lines:
                p_det = doa_cell.add_paragraph()
                p_det.paragraph_format.line_spacing = 1.15
                
                # Check if it has transliteration (*...*) or starts with Artinya:
                if det.startswith("*") and not det.startswith("*Artinya"):
                    p_det.alignment = WD_ALIGN_PARAGRAPH.CENTER
                    p_det.paragraph_format.space_before = Pt(1)
                    p_det.paragraph_format.space_after = Pt(3)
                    tokens = parse_inline_markdown(det)
                    add_formatted_runs(p_det, tokens, base_color=RGBColor(22, 101, 52), base_size=Pt(10), font_name="Calibri")
                elif "Artinya:" in det:
                    p_det.alignment = WD_ALIGN_PARAGRAPH.LEFT
                    p_det.paragraph_format.space_before = Pt(2)
                    p_det.paragraph_format.space_after = Pt(3)
                    tokens = parse_inline_markdown(det)
                    add_formatted_runs(p_det, tokens, base_color=RGBColor(51, 65, 85), base_size=Pt(9.5), font_name="Calibri")
                else:
                    p_det.alignment = WD_ALIGN_PARAGRAPH.LEFT
                    p_det.paragraph_format.space_before = Pt(1)
                    p_det.paragraph_format.space_after = Pt(2)
                    tokens = parse_inline_markdown(det)
                    add_formatted_runs(p_det, tokens, base_color=RGBColor(51, 65, 85), base_size=Pt(9.5), font_name="Calibri")
            
            p_post_doa = doc.add_paragraph()
            p_post_doa.paragraph_format.space_before = Pt(0)
            p_post_doa.paragraph_format.space_after = Pt(4)
            continue
            
        # 9. List Level 1 (- ...)
        if line.startswith("- "):
            item_text = line[2:].strip()
            tokens = parse_inline_markdown(item_text)
            
            p_li = doc.add_paragraph(style='List Bullet')
            p_li.paragraph_format.space_before = Pt(0)
            p_li.paragraph_format.space_after = Pt(2.5)
            p_li.paragraph_format.line_spacing = 1.15
            add_formatted_runs(p_li, tokens, base_color=RGBColor(30, 41, 59), base_size=Pt(10.5), font_name="Calibri")
            i += 1
            continue
            
        # 10. List Level 2 (  - ...)
        if line.startswith("  - "):
            item_text = line[4:].strip()
            tokens = parse_inline_markdown(item_text)
            
            p_li2 = doc.add_paragraph(style='List Bullet 2')
            p_li2.paragraph_format.space_before = Pt(0)
            p_li2.paragraph_format.space_after = Pt(2.0)
            p_li2.paragraph_format.line_spacing = 1.15
            add_formatted_runs(p_li2, tokens, base_color=RGBColor(51, 65, 85), base_size=Pt(10.0), font_name="Calibri")
            i += 1
            continue
            
        # 11. List Level 3 (    - ...)
        if line.startswith("    - "):
            item_text = line[6:].strip()
            tokens = parse_inline_markdown(item_text)
            
            p_li3 = doc.add_paragraph(style='List Bullet 3')
            p_li3.paragraph_format.space_before = Pt(0)
            p_li3.paragraph_format.space_after = Pt(1.5)
            p_li3.paragraph_format.line_spacing = 1.15
            add_formatted_runs(p_li3, tokens, base_color=RGBColor(71, 85, 105), base_size=Pt(9.5), font_name="Calibri")
            i += 1
            continue
            
        # 12. Regular Paragraph
        tokens = parse_inline_markdown(s)
        p_norm = doc.add_paragraph()
        p_norm.paragraph_format.space_before = Pt(2)
        p_norm.paragraph_format.space_after = Pt(4)
        p_norm.paragraph_format.line_spacing = 1.15
        add_formatted_runs(p_norm, tokens, base_color=RGBColor(30, 41, 59), base_size=Pt(10.5), font_name="Calibri")
        i += 1

    doc.save(docx_path)
    print(f"Berhasil mengonversi dan menyimpan dokumen ke {docx_path}")

if __name__ == "__main__":
    create_document("ringkasan-revisi.md", "ringkasan-revisi.docx")
