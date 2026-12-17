# ValidationTool

Checks if a given json file conforms to visualisation format.

## Usage

Has zero return code if valid or non-zero return code if not valid and errors printed to stderr.

> ccsh check \<json file> [--plugin \<file.ccplugin>]...

With `--plugin`, the content of the plugin's lens is also checked against the plugin's manifest. A plugin lens
without a matching `--plugin` is only a warning.
