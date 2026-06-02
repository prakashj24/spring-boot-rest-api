from pathlib import Path
import textwrap

from fpdf import FPDF


def normalize_line(line: str) -> str:
    text = line.rstrip("\n")
    text = text.replace("\t", "    ")
    # fpdf core fonts are latin-1; normalize common markdown chars.
    text = text.replace("\u2013", "-").replace("\u2014", "-").replace("\u2019", "'")
    text = text.replace("\u201c", '"').replace("\u201d", '"').replace("\u2026", "...")
    return text


def safe_line(line: str, width: int = 100) -> str:
    if not line:
        return ""
    if " " not in line and len(line) > width:
        chunks = [line[i:i + width] for i in range(0, len(line), width)]
        return " ".join(chunks)
    return line


def write_markdown_to_pdf(input_path: Path, output_path: Path) -> None:
    pdf = FPDF(format="A4")
    pdf.set_margins(12, 12, 12)
    pdf.set_auto_page_break(auto=True, margin=12)
    pdf.add_page()
    pdf.set_font("Courier", size=10)

    for raw in input_path.read_text(encoding="utf-8").splitlines():
        line = safe_line(normalize_line(raw))
        if line.startswith("## "):
            pdf.ln(2)
            pdf.set_font("Courier", style="B", size=13)
            pdf.multi_cell(186, 7, line[3:].strip())
            pdf.set_font("Courier", size=10)
            continue
        if line.startswith("# "):
            pdf.ln(2)
            pdf.set_font("Courier", style="B", size=15)
            pdf.multi_cell(186, 8, line[2:].strip())
            pdf.set_font("Courier", size=10)
            continue
        if line.startswith("### "):
            pdf.ln(1)
            pdf.set_font("Courier", style="B", size=11)
            pdf.multi_cell(186, 6, line[4:].strip())
            pdf.set_font("Courier", size=10)
            continue
        if line.startswith("- "):
            wrapped = textwrap.fill(f"* {line[2:].strip()}", width=95)
            pdf.multi_cell(186, 5, wrapped)
            continue
        wrapped = textwrap.fill(line, width=100) if line else ""
        pdf.multi_cell(186, 5, wrapped)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    pdf.output(str(output_path))


if __name__ == "__main__":
    project_root = Path(__file__).resolve().parents[1]
    source = project_root / "LEARNING_DOCUMENT.md"
    target = project_root / "LEARNING_DOCUMENT.pdf"
    write_markdown_to_pdf(source, target)
    print(f"Created: {target}")
