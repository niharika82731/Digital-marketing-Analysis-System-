# Testing documentation
| Area | Test | Where | Result in build environment |
|---|---|---|---|
| ML | health, model info (real metrics for 3 models), valid prediction, missing and invalid input | ml-service/tests | PASS (automated) |
| ML | text analysis (CTA, offer, missing headline), text endpoint | ml-service/tests | PASS |
| ML | image analysis + OCR on generated image, bad image rejected | ml-service/tests | PASS |
| ML | video frame extraction (5 frames, duration), bad video rejected | ml-service/tests | PASS |
| Java logic | metric formulas, zero denominators, CSV valid/invalid rows, quoted fields, missing columns, ad templates, recommender | backend/src/test/java/com/dma/UtilTests.java | Same logic PASSED via javac harness; JUnit run needs `mvn test` on your machine |
| Frontend | production build | `npm run build` | PASS |
| Manual (run on your machine) | register, duplicate email, wrong password, protected route redirect | browser | to do |
| Manual | create/edit/delete campaign, search and filters | browser | to do |
| Manual | generate/edit/copy/save ad, poster download | browser | to do |
| Manual | upload image/video/text and view analysis; wrong file type error | browser | to do |
| Manual | manual result entry (clicks > impressions rejected), CSV import with a bad row | browser (dataset/sample_performance.csv) | to do |
| Manual | prediction with ML service running and stopped (friendly error) | browser | to do |
| Manual | dashboard numbers match records; second user cannot see first user's data | browser | to do |
| Manual | report view, CSV download, print to PDF | browser | to do |
Record your manual results in the last column and attach screenshots.
