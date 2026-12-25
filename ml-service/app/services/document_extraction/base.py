"""Shared contract for turning a resume file's raw bytes into plain text.
One concrete implementation per file format (see pdf_extractor.py), picked
at runtime by registry.py -- follows the same Protocol-based, Open/Closed
shape as LLMClient in llm_client.py (see CLAUDE.md, "Design principles").
"""

from dataclasses import dataclass
from typing import Protocol


@dataclass(frozen=True)
class ExtractedText:
    """A file's readable text plus how many words were left out of it
    because a reader could not see them (white, tiny or off-page text in a
    PDF) -- the ATS "no_hidden_text" check reports that count, since hidden
    text is how keyword stuffing and prompt injection get into a resume.
    """

    text: str
    hidden_word_count: int = 0


class DocumentTextExtractor(Protocol):
    """Anything that can turn a resume file's raw bytes into plain text, in
    correct reading order. Implemented once per supported file format.
    """

    def extract(self, file_bytes: bytes) -> ExtractedText:
        """Return the file's visible text content, reordered into correct
        reading order where the format's structure requires it (e.g.
        multi-column PDFs).
        """
        ...


class UnsupportedDocumentTypeError(Exception):
    """Raised by registry.get_extractor_for_filename() when no extractor is
    registered for a given file's extension (e.g. .doc or .odt).
    """


class UnreadableDocumentError(Exception):
    """Raised when a file has a supported extension but no resume can be read
    from it: it can't be opened, or it holds almost no text. The message is
    shown to the user as it is, so it says what to do about it.
    """


CANNOT_OPEN_MESSAGE = (
    "This file can't be opened. It may be damaged or password-protected. "
    "Please save it again as a PDF or DOCX and upload the new copy."
)

NO_TEXT_MESSAGE = (
    "We found almost no text in this file. It may be a scan or a picture of a resume. "
    "Please upload a PDF or DOCX exported from the program you wrote it in."
)

# Well below any real resume, and above the few words a scanning app stamps on
# its pages. A short but real resume is analysed; the ATS length check reports it.
MIN_READABLE_WORDS = 20


def require_readable(extracted: ExtractedText) -> None:
    """Raise UnreadableDocumentError if there is too little text to analyse:
    scoring and role matching would still return an answer, and it would mean nothing."""
    if len(extracted.text.split()) < MIN_READABLE_WORDS:
        raise UnreadableDocumentError(NO_TEXT_MESSAGE)
