package jsesh.ui.editor;

/// Listens to the typing in progress in an editor: the code being typed
/// (e.g. `A1`, not yet a sign), the separator which will join the next sign
/// to the previous one, and the input mode.
///
/// The text itself (edits, new text, caret moves) is reported to
/// [MDCModelEditionListener] instead.
///
/// It's usually convenient to display the code being typed, and as one may
/// want to use the same place for *all* the editors of an application, the
/// listener is also told when the editor gains or loses the focus.
///
/// All methods do nothing by default.
///
/// @see JMDCEditorWorkflow#addTypingListener(TypingListener)
public interface TypingListener {

    /// Called when the code being typed changes.
    ///
    /// @param code the new code (possibly empty).
    default void codeChanged(String code) {
    }

    /// Called when the separator changes (or is reset).
    ///
    /// @param separator the new separator (a space if none).
    default void separatorChanged(char separator) {
    }

    /// Called when the input mode (hieroglyphs, latin, transliteration...)
    /// changes.
    ///
    /// @param mode the new mode.
    default void inputModeChanged(InputMode mode) {
    }

    /// Called when the editor gains the focus.
    ///
    /// @param code the code being typed in this editor.
    default void focusGained(String code) {
    }

    /// Called when the editor loses the focus.
    default void focusLost() {
    }
}
