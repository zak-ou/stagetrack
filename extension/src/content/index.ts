import {extract} from "../extractors";
// The last expression is returned to the worker by scripting.executeScript.
extract(document,location.href);
