import {Config} from '@remotion/cli/config';

Config.setEntryPoint('src/index.ts');
Config.setVideoImageFormat('jpeg');
Config.setJpegQuality(92);
Config.setCodec('h264');
Config.setCrf(19);
// Sonst entsteht yuvj420p, das manche Player mit verfälschten Farben zeigen
Config.setColorSpace('bt709');
Config.setConcurrency(8);
