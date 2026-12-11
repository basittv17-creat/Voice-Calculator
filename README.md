# Voice Calculator — بول کر حساب

A local-first Android voice calculator and bill maker for Pakistani Urdu and Hindi users.

**Repository:** https://github.com/basittv17-creat/Voice-Calculator  
**Default branch:** main  
**Visibility:** Public  
**Authoritative project plan:** MASTER_COMMAND.md

## Project goal

Speak item names, quantities, units, and prices in Urdu or Hindi. Review and edit the recognized items, calculate totals, apply discounts, record payments, save bills locally, and export/share them.

Manual entry and bill calculations must remain useful offline. Voice recognition is planned around an on-device model; speech must not be sent to a cloud API.

## Planned features

- Urdu and Hindi language support, including correct RTL Urdu layout.
- Large voice-input control and an editable item list.
- Quantity and units such as kg, gram, litre, ml, piece, dozen, and packet.
- Clear distinction between per-unit price and full line price.
- Subtotal, discount, grand total, received amount, and remaining balance/change.
- Offline bill storage and bill history.
- PDF, print, share, CSV, and genuine XLSX export.
- No mandatory account, login, Firebase, paid API, or cloud speech service.

## Current repository status

The repository was created as a public GitHub repository. Its initial documentation foundation is now in place. The Android source implementation has not yet been started in this repository.

Read MASTER_COMMAND.md before beginning implementation. It contains the complete requirements, technical direction, phased plan, acceptance checklist, and the strict current-scope rule.

## Important current-scope rule

The initial coding phase is source-code and documentation work only. Do not run builds or compilation, do not generate APK/AAB or any other binary, and do not sign or upload build artifacts. The user will authorize build and device testing separately.

## Speech model caution

Offline recognition is a requirement, but Urdu/Hindi recognition quality must be evaluated on real devices and with real speakers before a model is treated as production-ready. The project plan records candidate model references and evaluation cautions. Do not claim recognition accuracy without measurements.

## Privacy and security

Do not commit credentials, signing keys, local machine configuration, private voice recordings, or build outputs. The final Privacy Policy must be written only after the implemented permissions, dependencies, data flows, and any optional model-download behavior have been audited.

## License

No open-source license has been selected yet. Public visibility allows people to view this repository, but it does not by itself grant permission to reuse, redistribute, or modify its contents.