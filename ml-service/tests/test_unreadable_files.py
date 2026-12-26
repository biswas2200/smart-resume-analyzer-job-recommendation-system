"""Files we can't get a resume out of are refused with a message the user can act on, not
analysed as if they were empty. Real extractors run on real (tiny) files built here; only
the pipeline is faked, since the point is that it is never reached.
"""

import io

import pytest
from docx import Document
from fastapi.testclient import TestClient

from app.main import app
from app.routers import upload

client = TestClient(app, raise_server_exceptions=False)

RESUME_LINE = "Asha Example Backend Developer Java Spring Boot PostgreSQL Docker Git at Example Tech since 2022 with BTech"


def _pdf(text: str = "") -> bytes:
    """A valid one-page PDF showing `text`; with none, what a scan looks like to a text reader."""
    stream = f"BT /F1 8 Tf 20 700 Td ({text}) Tj ET".encode()
    objects = [
        b"<</Type/Catalog/Pages 2 0 R>>",
        b"<</Type/Pages/Kids[3 0 R]/Count 1>>",
        b"<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>",
        b"<</Length %d>>stream\n%s\nendstream" % (len(stream), stream),
        b"<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>",
    ]
    out, offsets = b"%PDF-1.4\n", []
    for number, body in enumerate(objects, start=1):
        offsets.append(len(out))
        out += b"%d 0 obj%s\nendobj\n" % (number, body)
    xref = len(out)
    out += b"xref\n0 6\n0000000000 65535 f \n" + b"".join(b"%010d 00000 n \n" % o for o in offsets)
    return out + b"trailer<</Size 6/Root 1 0 R>>\nstartxref\n%d\n%%%%EOF" % xref


def _docx(text: str = "") -> bytes:
    document = Document()
    document.add_paragraph(text)
    buffer = io.BytesIO()
    document.save(buffer)
    return buffer.getvalue()


@pytest.fixture
def analysed(monkeypatch) -> list[str]:
    """The texts that reached the pipeline."""
    texts: list[str] = []

    def record(resume_text: str, **_):
        texts.append(resume_text)
        raise RuntimeError("stop here")

    monkeypatch.setattr(upload.analysis_pipeline, "analyze_text", record)
    monkeypatch.setattr(upload, "parse_resume", record)
    return texts


def _post(filename: str, content: bytes, path: str = "/analyze-file"):
    return client.post(path, files={"file": (filename, content)})


@pytest.mark.parametrize("path", ["/analyze-file", "/parse-file"])
@pytest.mark.parametrize("filename, content", [
    ("damaged.pdf", b"%PDF-1.4 this is not really a pdf"),
    ("empty.pdf", b""),
    ("damaged.docx", b"this is not a zip archive"),
    ("cut-off.docx", _docx(RESUME_LINE)[:2000]),
], ids=["damaged-pdf", "empty-pdf", "damaged-docx", "cut-off-docx"])
def test_a_file_that_cannot_be_opened_is_refused(analysed, path, filename, content):
    response = _post(filename, content, path)

    assert response.status_code == 422
    assert "can't be opened" in response.json()["detail"]
    assert analysed == []


@pytest.mark.parametrize("filename, content", [
    ("scan.pdf", _pdf()),
    ("scan-with-app-stamp.pdf", _pdf("Scanned with a phone app")),
    ("picture-only.docx", _docx()),
], ids=["scan", "scan-with-app-stamp", "picture-only-docx"])
def test_a_file_with_almost_no_text_is_refused(analysed, filename, content):
    response = _post(filename, content)

    assert response.status_code == 422
    assert "scan" in response.json()["detail"]
    assert analysed == []


@pytest.mark.parametrize("filename, content", [
    ("short.pdf", _pdf(f"{RESUME_LINE} in Computer Science from Pune University 2021")),
    ("short.docx", _docx(f"{RESUME_LINE} in Computer Science from Pune University 2021")),
], ids=["pdf", "docx"])
def test_a_short_but_readable_resume_is_still_analysed(analysed, filename, content):
    _post(filename, content)

    assert len(analysed) == 1 and "Pune University" in analysed[0]


def test_a_bug_of_ours_is_not_blamed_on_the_file(monkeypatch):
    from app.services.document_extraction import pdf_extractor

    def broken(*_):
        raise KeyError("x0")

    monkeypatch.setattr(pdf_extractor, "_split_hidden_words", broken)

    assert _post("fine.pdf", _pdf(RESUME_LINE)).status_code == 500
