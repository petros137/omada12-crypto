// Παράγει το Paradoteo2.pdf από το Paradoteo2.html με τον Microsoft Edge (headless).
// Ο σύνδεσμος του video διαβάζεται από το video-url.txt· αν είναι κενό, το 2.7 δείχνει ότι εκκρεμεί.
// Εκτέλεση από τον φάκελο docs/P2:  node build-paradoteo2.js
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');

const dir = __dirname;
const urlFile = path.join(dir, 'video-url.txt');
const url = fs.existsSync(urlFile) ? fs.readFileSync(urlFile, 'utf8').trim() : '';
const video = url
  ? `<p><b>Σύνδεσμος:</b> <a href="${url}">${url}</a></p>`
  : '<p class="pending"><b>Εκκρεμεί:</b> ο σύνδεσμος YouTube δεν έχει προστεθεί ακόμη (video-url.txt).</p>';

const html = fs.readFileSync(path.join(dir, 'Paradoteo2.html'), 'utf8').replace('{{VIDEO}}', video);
const tmp = path.join(dir, '.Paradoteo2.build.html');
fs.writeFileSync(tmp, html, 'utf8');

const edges = [
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Microsoft/Edge/Application/msedge.exe',
];
const edge = edges.find(p => fs.existsSync(p));
if (!edge) throw new Error('Δεν βρέθηκε ο Microsoft Edge');
const out = path.join(dir, 'Paradoteo2.pdf');
execFileSync(edge, ['--headless=new', '--disable-gpu', '--no-pdf-header-footer',
  '--print-to-pdf=' + out, 'file:///' + tmp.replace(/\\/g, '/')], { stdio: 'inherit' });
fs.unlinkSync(tmp);
console.log((url ? 'Με video: ' + url : 'ΧΩΡΙΣ video (εκκρεμεί)') + ' -> ' + out);
